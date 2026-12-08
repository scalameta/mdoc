package mdoc.internal.sourcecode

import scala.language.implicitConversions
import scala.quoted.*

trait StatementMacro {
  inline def apply[T](v: => T): SourceStatement[T] = ${ Macros.text('v) }
}

object Macros {

  def text[T: Type](v: Expr[T])(using ctx: Quotes): Expr[SourceStatement[T]] = {
    import ctx.reflect.{*, given}
    val txt = v.asTerm.pos.sourceCode.getOrElse("")
    '{ SourceStatement[T]($v, ${ Expr(txt) }) }
  }
}
