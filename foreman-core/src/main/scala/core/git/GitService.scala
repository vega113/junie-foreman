package core.git

import cats.effect.*

trait GitService:
  def createBranch(name: String): IO[Unit]
  def commitAll(message: String): IO[Unit]
