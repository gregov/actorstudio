package com.actorStudio

import akka.actor.{Actor, ActorLogging, Props}

import scala.concurrent.ExecutionContext.Implicits.global
import com.actorStudio.DocumentService._
import com.typesafe.config.ConfigFactory

import scala.collection.mutable.ListBuffer
import scala.concurrent.duration._
/**
  * Created by greg on 2016-10-04.
  */
class IndexerActor extends BaseActor{

  import IndexerActor._
  lazy val fetcher = context.actorSelection("../Fetcher")
  lazy val bookkeeper = context.actorSelection("../Bookkeeper")
  lazy val flushInterval = ConfigFactory.load(Option(System.getProperty("config.resource"))
    .getOrElse("application.conf")).getInt("indexer.flushInterval")
  lazy val batchSize = ConfigFactory.load(Option(System.getProperty("config.resource"))
    .getOrElse("application.conf")).getInt("indexer.batchSize")

  val buffer = ListBuffer[Document]()

  def bulkIndex() = {
    val count = buffer.length
    log.info(s"Buffer is filled up, indexing $count documents")
    indexDocuments(buffer)
    buffer.foreach(x => bookkeeper ! BookkeeperActor.EndProcess(x.docId))
    buffer.clear()
    if(rollTheDice()) context.stop(self)
  }

  def receive = {
    case Initialize =>
      log.info("IndexerActor starting")
      fetcher ! FetcherActor.FeedMe
    case doc:Document =>
      buffer.append(doc)
      if(buffer.length >= 100) bulkIndex()
      context.system.scheduler.scheduleOnce(30.seconds, self, FlushReminder(doc.docId))
      fetcher ! FetcherActor.FeedMe
    case FlushReminder(lastDocId) =>
      // if the last doc is still the same after 30 secs we can trigger a flush
      if(buffer.last.docId == lastDocId) bulkIndex()
  }

    override def postRestart(reason: Throwable) {
      super.postRestart(reason)
      log.info(s"Restarted because of ${reason.getMessage}")
      self ! Initialize
    }
}


object IndexerActor {
  val props = Props[IndexerActor]
  case object Initialize
  case class FlushReminder(lastDocId:String)
}