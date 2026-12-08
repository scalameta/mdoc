package mdoc.modifiers

import com.github.plokhotnyuk.jsoniter_scala.core.*
import com.github.plokhotnyuk.jsoniter_scala.macros.*

object ImportMapJsonIr {

  type Scope = Map[String, String]

  final case class ImportMap(
      val imports: Map[String, String],
      val scopes: Option[Map[String, Scope]]
  )

  object ImportMap {
    implicit val codec: JsonValueCodec[ImportMap] = JsonCodecMaker.make
  }

}
