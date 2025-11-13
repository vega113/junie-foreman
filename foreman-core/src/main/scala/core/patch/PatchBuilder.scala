package core.patch

import com.github.difflib.{DiffUtils, UnifiedDiffUtils}
import java.nio.file.Path
import scala.jdk.CollectionConverters.*

object PatchBuilder:
  def unifiedDiff(target: Path, before: List[String], after: List[String], context: Int = 0): String =
    val relative = target.toString.replace("\\", "/")
    val patch = DiffUtils.diff(before.asJava, after.asJava)
    val unified = UnifiedDiffUtils.generateUnifiedDiff(
      s"a/$relative",
      s"b/$relative",
      before.asJava,
      patch,
      context
    )
    if unified.isEmpty then ""
    else unified.asScala.mkString("\n") + "\n"
