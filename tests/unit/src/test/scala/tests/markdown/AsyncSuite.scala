package tests.markdown

class AsyncSuite extends BaseMarkdownSuite {
  check(
    "await",
    """
      |```scala mdoc
      |import scala.concurrent._, duration._, ExecutionContext.Implicits.global
      |Await.result(Future(1), Duration("500ms"))
      |```
    """.stripMargin,
    """|```scala
       |import scala.concurrent._, duration._, ExecutionContext.Implicits.global
       |Await.result(Future(1), Duration("500ms"))
       |// res0: Int = 1
       |```
    """.stripMargin
  )

  checkError(
    "timeout",
    """
      |```scala mdoc
      |import scala.concurrent._, duration._, ExecutionContext.Implicits.global
      |Await.result(Future(Thread.sleep(1000)), Duration("10ms"))
      |```
    """.stripMargin,
    """|error: timeout.md:4:1: Futures timed out after [10 milliseconds]
       |Await.result(Future(Thread.sleep(1000)), Duration("10ms"))
       |^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^
       |java.util.concurrent.TimeoutException: Futures timed out after [10 milliseconds]
       |	at scala.concurrent.impl.Promise$DefaultPromise.ready(Promise.scala:269)
       |	at scala.concurrent.impl.Promise$DefaultPromise.result(Promise.scala:273)
       |	at scala.concurrent.Await$.$anonfun$result$1(package.scala:223)
       |	at scala.concurrent.BlockContext$DefaultBlockContext$.blockOn(BlockContext.scala:57)
       |	at scala.concurrent.Await$.result(package.scala:146)
       |	at repl.MdocSession$MdocApp.<init>(timeout.md:11)
       |	at repl.MdocSession$.app(timeout.md:3)
       |""".stripMargin,
    compat = Map(
      Compat.Scala211 ->
        """|error: timeout.md:4:1: Futures timed out after [10 milliseconds]
           |Await.result(Future(Thread.sleep(1000)), Duration("10ms"))
           |^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^
           |java.util.concurrent.TimeoutException: Futures timed out after [10 milliseconds]
           |	at scala.concurrent.impl.Promise$DefaultPromise.ready(Promise.scala:223)
           |	at scala.concurrent.impl.Promise$DefaultPromise.result(Promise.scala:227)
           |	at scala.concurrent.Await$$anonfun$result$1.apply(package.scala:190)
           |	at scala.concurrent.BlockContext$DefaultBlockContext$.blockOn(BlockContext.scala:53)
           |	at scala.concurrent.Await$.result(package.scala:190)
           |	at repl.MdocSession$MdocApp.<init>(timeout.md:11)
           |	at repl.MdocSession$.app(timeout.md:3)
           |""".stripMargin,
      Compat.Full("2.12.12") ->
        """|error: timeout.md:4:1: Futures timed out after [10 milliseconds]
           |Await.result(Future(Thread.sleep(1000)), Duration("10ms"))
           |^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^
           |java.util.concurrent.TimeoutException: Futures timed out after [10 milliseconds]
           |	at scala.concurrent.impl.Promise$DefaultPromise.ready(Promise.scala:259)
           |	at scala.concurrent.impl.Promise$DefaultPromise.result(Promise.scala:263)
           |	at scala.concurrent.Await$.$anonfun$result$1(package.scala:223)
           |	at scala.concurrent.BlockContext$DefaultBlockContext$.blockOn(BlockContext.scala:57)
           |	at scala.concurrent.Await$.result(package.scala:146)
           |	at repl.MdocSession$MdocApp.<init>(timeout.md:11)
           |	at repl.MdocSession$.app(timeout.md:3)
           |""".stripMargin,
      Compat.Scala213 ->
        """|error: timeout.md:4:1: Future timed out after [10 milliseconds]
           |Await.result(Future(Thread.sleep(1000)), Duration("10ms"))
           |^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^
           |java.util.concurrent.TimeoutException: Future timed out after [10 milliseconds]
           |	at scala.concurrent.Future$.timeoutError(Future.scala:581)
           |	at scala.concurrent.impl.Promise$DefaultPromise.tryAwait0(Promise.scala:258)
           |	at scala.concurrent.impl.Promise$DefaultPromise.result(Promise.scala:271)
           |	at scala.concurrent.Await$.$anonfun$result$1(package.scala:208)
           |	at scala.concurrent.BlockContext$DefaultBlockContext$.blockOn(BlockContext.scala:62)
           |	at scala.concurrent.Await$.result(package.scala:125)
           |	at repl.MdocSession$MdocApp.<clinit>(timeout.md:11)
           |	at repl.MdocSession$.app(timeout.md:3)
           |""".stripMargin,
      Compat.ScalaNext ->
        """|error: timeout.md:4:1: Future timed out after [10 milliseconds]
           |Await.result(Future(Thread.sleep(1000)), Duration("10ms"))
           |^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^
           |java.util.concurrent.TimeoutException: Future timed out after [10 milliseconds]
           | at scala.concurrent.Future$.timeoutError(Future.scala:615)
           | at scala.concurrent.impl.Promise$DefaultPromise.tryAwait0(Promise.scala:276)
           | at scala.concurrent.impl.Promise$DefaultPromise.result(Promise.scala:289)
           | at scala.concurrent.Await$.result$$anonfun$1(package.scala:216)
           | at scala.concurrent.BlockContext$DefaultBlockContext$.blockOn(BlockContext.scala:67)
           | at scala.concurrent.Await$.result(package.scala:133)
           | at repl.MdocSession$MdocApp.<clinit>(timeout.md:13)
           | at repl.MdocSession$.app(timeout.md:3)
           |""".stripMargin,
      Compat.Scala39 ->
        """|error: timeout.md:4:1: Future timed out after [10 milliseconds]
           |Await.result(Future(Thread.sleep(1000)), Duration("10ms"))
           |^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^
           |java.util.concurrent.TimeoutException: Future timed out after [10 milliseconds]
           | at scala.concurrent.Future$.timeoutError(Future.scala:612)
           | at scala.concurrent.impl.Promise$DefaultPromise.tryAwait0(Promise.scala:272)
           | at scala.concurrent.impl.Promise$DefaultPromise.result(Promise.scala:285)
           | at scala.concurrent.Await$.result$$anonfun$1(package.scala:216)
           | at scala.concurrent.BlockContext$DefaultBlockContext$.blockOn(BlockContext.scala:67)
           | at scala.concurrent.Await$.result(package.scala:133)
           | at repl.MdocSession$MdocApp.<clinit>(timeout.md:13)
           | at repl.MdocSession$.app(timeout.md:3)
           |""".stripMargin,
      Compat.Scala3 ->
        """|error: timeout.md:4:1: Future timed out after [10 milliseconds]
           |Await.result(Future(Thread.sleep(1000)), Duration("10ms"))
           |^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^
           |java.util.concurrent.TimeoutException: Future timed out after [10 milliseconds]
           |	at scala.concurrent.Future$.timeoutError(Future.scala:581)
           |	at scala.concurrent.impl.Promise$DefaultPromise.tryAwait0(Promise.scala:258)
           |	at scala.concurrent.impl.Promise$DefaultPromise.result(Promise.scala:271)
           |	at scala.concurrent.Await$.$anonfun$result$1(package.scala:208)
           |	at scala.concurrent.BlockContext$DefaultBlockContext$.blockOn(BlockContext.scala:62)
           |	at scala.concurrent.Await$.result(package.scala:125)
           |	at repl.MdocSession$MdocApp.<clinit>(timeout.md:13)
           |	at repl.MdocSession$.app(timeout.md:3)
           |""".stripMargin,
      Compat.Scala38 ->
        """|error: timeout.md:4:1: Future timed out after [10 milliseconds]
           |Await.result(Future(Thread.sleep(1000)), Duration("10ms"))
           |^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^
           |java.util.concurrent.TimeoutException: Future timed out after [10 milliseconds]
           | at scala.concurrent.Future$.timeoutError(Future.scala:580)
           | at scala.concurrent.impl.Promise$DefaultPromise.tryAwait0(Promise.scala:247)
           | at scala.concurrent.impl.Promise$DefaultPromise.result(Promise.scala:260)
           | at scala.concurrent.Await$.result$$anonfun$1(package.scala:209)
           | at scala.concurrent.BlockContext$DefaultBlockContext$.blockOn(BlockContext.scala:63)
           | at scala.concurrent.package$.blocking(package.scala:126)
           | at scala.concurrent.Await$.result(package.scala:209)
           | at repl.MdocSession$MdocApp.<clinit>(timeout.md:13)
           | at repl.MdocSession$.app(timeout.md:3)
           |""".stripMargin
    )
  )

  check(
    "reset-class".flaky,
    """
      |```scala mdoc
      |import scala.concurrent._, duration._, ExecutionContext.Implicits.global
      |val x = 1
      |Await.result(Future(x), Duration("100ms"))
      |```
    """.stripMargin,
    """|
       |```scala
       |import scala.concurrent._, duration._, ExecutionContext.Implicits.global
       |val x = 1
       |// x: Int = 1
       |Await.result(Future(x), Duration("100ms"))
       |// res0: Int = 1
       |```
       |
       |""".stripMargin
  )

  check(
    "println".flaky,
    """
      |```scala mdoc
      |import scala.concurrent._, duration._, ExecutionContext.Implicits.global
      |val done = scala.concurrent.Promise[Unit]()
      |global.execute(new Runnable {
      |  override def run(): Unit = {
      |    Thread.sleep(20)
      |    println("Hello from other thread!")
      |    done.success(())
      |  }
      |})
      |Await.result(done.future, Duration("100ms"))
      |```
    """.stripMargin,
    """|```scala
       |import scala.concurrent._, duration._, ExecutionContext.Implicits.global
       |val done = scala.concurrent.Promise[Unit]()
       |// done: Promise[Unit] = Future(Success(()))
       |global.execute(new Runnable {
       |  override def run(): Unit = {
       |    Thread.sleep(20)
       |    println("Hello from other thread!")
       |    done.success(())
       |  }
       |})
       |Await.result(done.future, Duration("100ms"))
       |// Hello from other thread!
       |```
       |""".stripMargin
  )
}
