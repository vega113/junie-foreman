
package core.retry

object RetryPolicy:
  val maxAttempts = 5
  val backoffMillis = 500
