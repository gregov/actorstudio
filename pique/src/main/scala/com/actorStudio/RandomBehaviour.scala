package com.actorStudio

import com.typesafe.config.ConfigFactory
import sun.font.TrueTypeFont

/**
  * Created by greg on 2016-10-03.
  * TODO: use Mixin to properly test a non-crashing instance
  */
trait RandomBehaviour {

  lazy val config = ConfigFactory.load(Option(System.getProperty("config.resource")).getOrElse("application.conf"))

  var minTime = config.getInt("actors.minpausetime")
  var maxTime = config.getInt("actors.maxpausetime")
  var crashRate = config.getDouble("actors.crashrate")

  def die(): Unit ={
    throw(new Exception("Oops"))
  }

  def rollTheDice(): Boolean ={
    val rnd = new scala.util.Random
    val range = minTime to maxTime
    val pause = minTime + rnd.nextInt(maxTime - minTime)
    Thread.sleep(pause)

    val crash = rnd.nextFloat() < crashRate
    if(crash) die()
    crash
  }
}
