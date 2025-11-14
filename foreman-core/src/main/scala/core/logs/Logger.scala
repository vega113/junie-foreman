package core.logs

import cats.effect.IO
import java.nio.charset.StandardCharsets
import java.nio.file.{Files, Path, Paths, StandardOpenOption}
import java.time.Instant

/**
  * Simple logging facade that mirrors each message to stdout and to a log file.
  * Keeps the core/infra modules decoupled from any specific logging framework
  * while still giving us timestamped output for later inspection.
  */
object Logger:
  private val logsDir: Path = Paths.get("target", "junie", "logs")
  private val activityLog: Path = logsDir.resolve("activity.log")

  def log(message: String): IO[Unit] =
    val line = s"[${Instant.now()}] $message"
    IO.println(line) *> appendLine(line)

  def error(message: String, err: Throwable): IO[Unit] =
    log(s"ERROR: $message :: ${err.getMessage}")

  private def appendLine(line: String): IO[Unit] =
    IO.blocking {
      Files.createDirectories(logsDir)
      Files.writeString(
        activityLog,
        line + System.lineSeparator(),
        StandardCharsets.UTF_8,
        StandardOpenOption.CREATE,
        StandardOpenOption.APPEND
      )
    }.void
