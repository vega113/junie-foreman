
package core.task

import cats.effect.*
import java.nio.file.*
import pureconfig.{ConfigReader, ConfigSource}
import pureconfig.module.yaml.YamlConfigSource
import pureconfig.generic.derivation.default.*

import core.model.*

final case class TaskFile(
  id: String,
  title: String,
  repo: Option[String],
  tags: Option[List[String]],
  goal: String,
  constraints: Option[List[String]],
  done_when: Option[List[String]],
  subtasks: List[String]
)

given ConfigReader[TaskFile] = ConfigReader.derived

object TaskLoader:
  private val tasksDir: Path = Paths.get("tasks")

  def load(id: String): IO[Task] =
    for
      path <- IO.pure(tasksDir.resolve(s"$id.md"))
      _ <- IO.raiseWhen(Files.notExists(path))(new RuntimeException(s"Task $id not found"))
      content <- IO.blocking(Files.readString(path))
      task <- IO.fromEither(parse(content))
    yield task

  private def parse(content: String): Either[Throwable, Task] =
    YamlConfigSource.string(content)
      .load[TaskFile]
      .left
      .map(err => new RuntimeException(err.toList.mkString("; ")))
      .map(toTask)

  private def toTask(raw: TaskFile): Task =
    Task(
      id = raw.id,
      title = raw.title,
      repo = raw.repo.getOrElse("local"),
      tags = raw.tags.getOrElse(Nil),
      goal = raw.goal.trim,
      constraints = raw.constraints.getOrElse(Nil),
      doneWhen = raw.done_when.getOrElse(Nil),
      subtasks = raw.subtasks.zipWithIndex.map { case (description, index) =>
        Subtask(s"${raw.id}-subtask-${index + 1}", description.trim)
      }
    )
