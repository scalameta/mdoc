package tests.markdown

/* A fenced code block nested in a blockquote carries the `> ` marker on every
 * line, as in a GitHub-style admonition:
 *
 *   > [!NOTE]
 *   > ```scala mdoc
 *   > val x = 1
 *   > ```
 *
 * allowCodeFenceBlockquote turns the support on. It is separate from
 * allowCodeFenceIndented: a blockquote marker is a container prefix, not
 * whitespace indentation.
 */
class BlockquoteFenceSuite extends BaseMarkdownSuite {

  private val blockquote = baseSettings().copy(allowCodeFenceBlockquote = true)

  check(
    "plain scala in a blockquote, trailing rule after it",
    """
      |> ```scala
      |> val x = 1
      |> ```
      |
      |---
    """.stripMargin,
    """
      |> ```scala
      |> val x = 1
      |> ```
      |
      |---
    """.stripMargin,
    settings = blockquote
  )

  check(
    "scala mdoc in a blockquote",
    """
      |> ```scala mdoc
      |> val msg = "Hello!"
      |> ```
    """.stripMargin,
    """
      |> ```scala
      |> val msg = "Hello!"
      |> // msg: String = "Hello!"
      |> ```
    """.stripMargin,
    settings = blockquote
  )

  check(
    "multi-line statement in a blockquote",
    """
      |> ```scala mdoc
      |> val xs = List(1, 2, 3)
      |>   .map(_ + 1)
      |>   .filter(_ > 2)
      |> ```
    """.stripMargin,
    """
      |> ```scala
      |> val xs = List(1, 2, 3)
      |>   .map(_ + 1)
      |>   .filter(_ > 2)
      |> // xs: List[Int] = List(3, 4)
      |> ```
    """.stripMargin,
    settings = blockquote
  )

  check(
    "github admonition with scala mdoc",
    """
      |> [!NOTE]
      |> This can be simplified to:
      |> ```scala mdoc
      |> val x = 1
      |> ```
      |
      |---
    """.stripMargin,
    """
      |> [!NOTE]
      |> This can be simplified to:
      |> ```scala
      |> val x = 1
      |> // x: Int = 1
      |> ```
      |
      |---
    """.stripMargin,
    settings = blockquote
  )

  check(
    "intro, blank line and leading-dot continuation in a blockquote",
    """
      |> Some intro:
      |> ```scala mdoc
      |> val list = List(
      |>     123,
      |>     456,
      |>     789
      |> )
      |>
      |> list
      |> .foreach(println)
      |> ```
    """.stripMargin,
    """
      |> Some intro:
      |> ```scala
      |> val list = List(
      |>     123,
      |>     456,
      |>     789
      |> )
      |> // list: List[Int] = List(123, 456, 789)
      |>
      |> list
      |> .foreach(println)
      |> // 123
      |> // 456
      |> // 789
      |> ```
    """.stripMargin,
    settings = blockquote
  )

  check(
    "blank quoted line written as a bare marker",
    "\n> ```scala\n> val a = 1\n>\n> val b = 2\n> ```\n",
    "\n> ```scala\n> val a = 1\n>\n> val b = 2\n> ```\n",
    settings = blockquote
  )

  check(
    "blank quoted line written as a marker and a space",
    "\n> ```scala\n> val a = 1\n> \n> val b = 2\n> ```\n",
    "\n> ```scala\n> val a = 1\n>\n> val b = 2\n> ```\n",
    settings = blockquote
  )

  check(
    "blank quoted line written as a marker and spaces",
    "\n> ```scala\n> val a = 1\n>   \n> val b = 2\n> ```\n",
    "\n> ```scala\n> val a = 1\n>   \n> val b = 2\n> ```\n",
    settings = blockquote
  )

  check(
    "blockquote fence off by default",
    """
      |> ```scala mdoc
      |> val x = 1
      |> ```
      |
      |---
    """.stripMargin,
    """
      |> ```scala mdoc
      |> val x = 1
      |> ```
      |
      |---
    """.stripMargin
  )
}
