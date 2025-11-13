package core.checks

import cats.effect.*

trait CheckRunner:
  def runAll(commands: List[String]): IO[Boolean]
