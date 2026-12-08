package mdoc.internal.markdown

import java.util as ju
import mdoc.interfaces as i
import java.nio.file.Path

case class EvaluatedMarkdownDocument(
    val diagnostics: ju.List[i.Diagnostic],
    val content: String
) extends mdoc.interfaces.EvaluatedMarkdownDocument
