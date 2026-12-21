package com.actorStudio

import akka.actor.{Actor, ActorLogging}

/**
  * Created by greg on 2016-10-07.
  */
case object CrashException extends RuntimeException("Crash!")

abstract class BaseActor extends Actor with RandomBehaviour with ActorLogging{
  override def die(): Unit ={
    log.error("I'm dying")
    throw CrashException
  }
}
