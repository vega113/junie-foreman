package core.engine

import cats.effect.IO
import core.model.ExecutionPlan

trait ForemanEngine:
  def planTask(taskId: String): IO[ExecutionPlan]
  def runTask(taskId: String): IO[Unit]
  def continueTask(taskId: String): IO[Unit]
  def showStatus(taskId: String): IO[Unit]
