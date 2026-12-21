package com.actorStudio

import akka.actor.ActorSystem
import akka.testkit.{ImplicitSender, TestActorRef, TestKit}
import org.scalatest.WordSpecLike
import org.scalatest.Matchers
import org.scalatest.BeforeAndAfterAll

/**
  * Created by greg on 2016-10-07.
  */
class BookkeeperActorSpec(_system: ActorSystem) extends TestKit(_system) with ImplicitSender
  with WordSpecLike with Matchers with BeforeAndAfterAll {

  val bookkeeperRef = TestActorRef[BookkeeperActor]
  val bookkeeper = bookkeeperRef.underlyingActor

  def this() = this(ActorSystem("MySpec"))

  override def afterAll {
    TestKit.shutdownActorSystem(system)
  }

  "A Bookkeeper actor" must {
    "record a docId on receive of StartProcess" in {
      bookkeeperRef ! BookkeeperActor.StartProcess("pong")
      bookkeeper.pending should contain("pong")
    }
  }
}