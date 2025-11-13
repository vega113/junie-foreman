package workers

import cats.effect.*
import core.worker.*

object JunieWorkerProvider:
  def make: IO[WorkerProvider] =
    IO.pure(
      new WorkerProvider:
        private val registry: Map[String, Worker] = Map(
          CodexScalaWorker.id -> CodexScalaWorker,
          CodexAngularWorker.id -> CodexAngularWorker,
          FilesystemWorker.id -> FilesystemWorker,
          CheckWorker.id -> CheckWorker
        )

        private val fallback: Worker = CodexScalaWorker

        override def defaultWorker: Worker = fallback

        override def workerFor(id: String): IO[Worker] =
          IO.pure(registry.getOrElse(id, fallback))
    )
