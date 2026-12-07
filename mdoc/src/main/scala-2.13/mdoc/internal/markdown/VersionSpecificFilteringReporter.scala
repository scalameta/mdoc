package mdoc.internal.markdown

import scala.annotation.nowarn
import scala.tools.nsc.Settings
import scala.tools.nsc.reporters.FilteringReporter
import scala.reflect.internal.util.Position

trait VersionSpecificFilteringReporter extends FilteringReporter { self: FilterStoreReporter =>
  // older 2.13 versions lack the overload with actions; mdoc runs on the user's compiler
  @nowarn("cat=deprecation")
  override def doReport(pos: Position, msg: String, severity: Severity): Unit =
    add(pos, msg, severity)
}
