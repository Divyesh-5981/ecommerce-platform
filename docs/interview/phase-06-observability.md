# Phase 6 interview questions: Logs, metrics and traces

**How to structure an answer:** the direct answer, the reason, an example from this project, the trade-off. Then stop.

## 1. A customer says that their order failed at 14:32. How do you find out why?

**Key points:** start with the trace id, trace for where, logs for why, dashboard for how many.

**Say it like this:** "First I need the trace id. Our error answers contain it, so the customer may have it already. If not, I search the logs for the order id, and each line has the trace id. The trace shows the whole path through seven services, so I see where it stopped or where it was slow. Then I open the logs of that trace to see why. After that I look at the dashboard: is it one customer, or everybody since 14:30?"

**Weak answer:** "I log in to the server and read the log files." With seven services and several copies, you don't know which server, and nothing connects the lines.

## 2. What is the difference between metrics, traces and logs?

**Key points:** that, where, why. Cost. Each one leads to the next.

**Say it like this:** "Metrics tell me that something is wrong, traces tell me where, and logs tell me why. Metrics are cheap, because a million requests are still one number. So I can keep them for long and put alerts on them. Traces and logs cost something per request, so I keep fewer of them. The important part is that they are connected: from a log line I can open the trace, and from the trace all its log lines."

**Weak answer:** "They are three ways to do the same thing." Then you would alert on logs and search for single orders in metrics, and both go badly.

## 3. Your services talk over Kafka. How does one trace survive that?

**Key points:** header, outbox breaks it, save the context in the row.

**Say it like this:** "The trace id travels as a message header, just as it does over HTTP, and Spring Kafka handles that. But we use an outbox. The message is sent later by a job, and that job runs outside the request, so the trace would end there. So I save the trace id in the outbox row, and the job puts it into the header. The same for payments, which a job takes later. Now one order is one trace, from the click to the email. The waiting time in the outbox shows as a gap, and that was useful: most of the 0.5 to 1 second is waiting, not work."

**Weak answer:** "The OpenTelemetry agent does that automatically." It follows threads, HTTP and Kafka. It cannot know that a row in your table belongs to a request from ten seconds ago.

## 4. Which alerts did you set up, and how did you choose them?

**Key points:** symptoms, an action for each, age not count, tested.

**Say it like this:** "I asked what a person would have to do something about. Eight things, for example: an order is undecided for five minutes, a message landed in a dead letter topic, more than 5% of requests fail. Each alert says what to do first. For waiting things I measure the age of the oldest one, because a thousand orders waiting for two seconds is fine and one order waiting for an hour is not. The rules have unit tests in the pipeline, and I caused each problem for real to see the email arrive."

**Weak answer:** "CPU over 80%, memory over 80%." A busy server can serve everyone well, and a broken one can be idle. People start to ignore such alerts.

## 5. Why don't you put the order id as a label on your metrics?

**Key points:** cardinality, memory, ids belong in logs and traces.

**Say it like this:** "Each different label value is a new time series, and Prometheus keeps active series in memory. With an order id, a busy day creates a hundred thousand series that are used once. That can bring Prometheus down, exactly when I need it. The same goes for URLs: I label with `/products/{id}`, not with the real id. If I need one order, I use logs and traces."

**Weak answer:** "It would make queries slow." Partly true, but the real danger is that the monitoring itself goes down.

## 6. What happens to your shop when the monitoring goes down?

**Key points:** nothing, not in the request path, proof, blind spot.

**Say it like this:** "Nothing that customers notice. Prometheus asks us, so there is nothing to wait for. Traces are sent by a background thread with a limited queue, and when the queue is full, traces are dropped. Logs go to the console, and a separate program picks them up. I tested it: with all six tools stopped, and also with two of them frozen, there were no errors and no slower answers. Frozen is the harder case, because the connection opens and nobody answers. What remains is a blind spot. In production I would use a service outside that tells me when my monitoring goes quiet."

**Weak answer:** "It is highly available, so it does not go down."

## 7. Your service has 512 MB and gets killed now and then, with nothing in the log. What is going on?

**Key points:** heap is not everything, the kernel kills, the budget must add up.

**Say it like this:** "That sounds like the kernel, not Java. If Java runs out of heap, I get an OutOfMemoryError. If the whole process needs more than the container has, Linux kills it at once and Java cannot write anything. People often give 75% to the heap and forget classes, compiled code and threads. I had this in my project: 384 MB heap allowed plus 225 MB for the rest, in a container with 512. My metrics showed it at 99% before it crashed. I gave it 640 MB with half for the heap, so the sum fits."

**Weak answer:** "I raise the memory until it stops." It may come back, because the heap percentage grows with it.

## Trade-off questions

| Question | Short answer |
|---|---|
| Prometheus asks, or services send? | Asking shows who is down, and needs to reach every service. Sending fits short jobs that are gone before anyone asks |
| All traces or a sample? | All while traffic is low. Later perhaps 5%, plus all with errors, which needs a collector that decides at the end of a trace |
| Average or percentile? | Percentile. The average hides the customers who suffer. But you cannot average percentiles of several servers, so we keep histograms and add those up |
| Loki or Elasticsearch? | Loki only indexes a few labels and is cheap. Elasticsearch indexes every word, so it searches faster and costs much more |
| Micrometer in the code or the Java agent? | The agent needs no code and sees SQL as well. We know our own code better, and we have one less thing that can surprise us at startup |
| One trace for the whole order, or one per message? | One, because the question is always "what happened to this order?". If one message starts thousands of others, separate traces with links are better |
