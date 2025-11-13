package core.config

import cats.effect.*
import java.nio.file.*
import pureconfig.{ConfigReader, ConfigSource}
import pureconfig.module.yaml.YamlConfigSource
import pureconfig.generic.derivation.default.*

final case class RouteConfig(when: String, worker: String)

final case class PolicyConfig(
  writeMode: String = "branch",
  branchPrefix: String = "junie/",
  requireApproval: Boolean = false
)

final case class Preferences(
  codingStyle: String = "scala-functional-cats",
  angularStyle: String = "standalone-signals",
  riskLevel: String = "low"
)

final case class JunieConfig(
  routes: List[RouteConfig] = List(
    RouteConfig("tag scala", "codex-scala"),
    RouteConfig("tag angular", "codex-angular"),
    RouteConfig("always", "codex-scala")
  ),
  checks: List[String] = List("echo \"Junie checks placeholder\""),
  policies: PolicyConfig = PolicyConfig(),
  preferences: Preferences = Preferences()
)

given ConfigReader[RouteConfig] = ConfigReader.derived
given ConfigReader[PolicyConfig] = ConfigReader.derived
given ConfigReader[Preferences] = ConfigReader.derived
given ConfigReader[JunieConfig] = ConfigReader.derived

object JunieConfigLoader:
  private val defaultPath: Path = Paths.get("junie.yaml")

  def load(path: Path = defaultPath): IO[JunieConfig] =
    IO.blocking {
      if Files.notExists(path) then JunieConfig()
      else
        YamlConfigSource.file(path).load[JunieConfig] match
          case Right(cfg) => cfg
          case Left(err) =>
            throw new RuntimeException(s"Junie config invalid: ${err.toList.mkString(", ")}")
    }
