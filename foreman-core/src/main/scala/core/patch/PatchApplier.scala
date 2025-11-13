package core.patch

import cats.effect.*
import java.io.File
import java.nio.charset.StandardCharsets
import java.nio.file.*
import scala.sys.process.*

object PatchApplier:
  def dryRun(patch: String): IO[Boolean] =
    if patch.isBlank then IO.pure(true)
    else runGitApply(Seq("--check"), patch).map(_ => true).handleError(_ => false)

  def applyPatch(patch: String): IO[Unit] =
    if patch.isBlank then IO.unit
    else runGitApply(Seq.empty, patch)

  def rollback(patch: String): IO[Unit] =
    if patch.isBlank then IO.unit
    else runGitApply(Seq("--reverse"), patch)

  def applyWithRollback(patch: String)(action: IO[Unit]): IO[Unit] =
    for
      ok <- dryRun(patch)
      _ <- IO.raiseWhen(!ok)(new RuntimeException("Patch failed dry run"))
      _ <- applyPatch(patch)
      attempt <- action.attempt
      _ <-
        attempt match
          case Left(err) => rollback(patch) *> IO.raiseError(err)
          case Right(_)  => IO.unit
    yield ()

  private def runGitApply(args: Seq[String], patch: String): IO[Unit] =
    IO.blocking {
      val temp = Files.createTempFile("junie-patch", ".diff")
      try
        Files.writeString(temp, patch, StandardCharsets.UTF_8)
        val command = Seq("git", "apply") ++ args :+ temp.toAbsolutePath.toString
        val exitCode = Process(command, new File(".")).!
        if exitCode != 0 then
          throw new RuntimeException(s"git apply failed (exit $exitCode)")
      finally Files.deleteIfExists(temp)
    }
