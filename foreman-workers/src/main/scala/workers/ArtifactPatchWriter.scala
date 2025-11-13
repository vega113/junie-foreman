package workers

import cats.effect.*
import java.nio.file.*
import scala.jdk.CollectionConverters.*
import core.patch.PatchBuilder

object ArtifactPatchWriter:
  def buildPatch(target: Path, entry: String): IO[String] =
    IO.blocking {
      Files.createDirectories(target.getParent)
      if Files.notExists(target) then Files.writeString(target, "")
      val existing = Files.readAllLines(target).asScala.toList
      val next = existing :+ entry
      PatchBuilder.unifiedDiff(target, existing, next)
    }
