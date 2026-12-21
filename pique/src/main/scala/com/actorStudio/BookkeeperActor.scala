package com.actorStudio

import akka.actor.{ActorLogging, Props}

import scala.concurrent.ExecutionContext.Implicits.global
import akka.persistence._
import com.typesafe.config.ConfigFactory

import scala.collection.mutable
import scala.concurrent.duration._
/**
  * Created by greg on 2016-10-05.
  * The bookkeeper keeps track of every id that has been de-queued
  * until it exits the system.
  *
  * For each document, after a predefined time it ensures that
  * the process has finished otherwise trigger a re-processing.
  * Every times the pending list is empty, the previous history
  * is dropped to keep memory usage low
  */

class BookkeeperActor extends PersistentActor with ActorLogging with RandomBehaviour{
  var pending = mutable.Set[String]() // state
  lazy val fetcher = context.actorSelection("../Fetcher")
  lazy val timeout = ConfigFactory.load(Option(System.getProperty("config.resource"))
    .getOrElse("application.conf")).getInt("actors.timeout")
  override def persistenceId = "bookkeeper-persistence-id"

  import BookkeeperActor._
  def setTimeout(docId:String) = {
    context.system.scheduler.scheduleOnce(timeout.seconds, self, TimeoutProcess(docId))
  }


  def receiveCommand: Receive = {
    case payload @ StartProcess(docId) =>
      persist(payload) {
        payload => pending.add(payload.docId)
      }
      setTimeout(docId)
      log.info(s"started processing document $docId")
      if(rollTheDice()) context.stop(self)
    case payload @ EndProcess(docId) =>
      persist(payload) {
        payload => pending.remove(payload.docId)
      }
      log.info(s"finished processing document $docId")
      rollTheDice()
      // Drop the entire history if pending is empty
      if (pending.isEmpty) {
        log.info("pending list is empty, dropping history")
        deleteMessages(lastSequenceNr)
      }

    case TimeoutProcess(docId) =>
      if(pending contains docId) {
        fetcher ! FetcherActor.FetchRequest(docId)
        log.info(s"Document $docId timed out, ping again the fetcher")
        setTimeout(docId)
      }
      if(rollTheDice()) context.stop(self)
  }

  def receiveRecover: Receive = {
    // here we should reschedule timeouts
    case payload : StartProcess => pending.add(payload.docId)
    case payload : EndProcess => pending.remove(payload.docId)
  }

}

object BookkeeperActor{
  val props = Props[BookkeeperActor]
  case class StartProcess(docId:String)
  case class EndProcess(docId:String)
  case class TimeoutProcess(docId:String)
}
