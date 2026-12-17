# Gaps and weaknesses

Good interviewers look for the weak points. That is not an attack. They want to see if you know your own work.

**How to answer:** say yes, it is missing. Say why. Say what you would do. Then stop. Never defend a gap, and never invent an answer.

| Instead of | Say |
|---|---|
| "That is not really a problem, because..." | "Yes, that is missing." |
| "I ran out of time." | "I left it out on purpose, because..." and only if that is true |
| A guess | "I don't know. I would look at this first: ..." |

## About you and the project

### 1. Did you use AI to build this?

**Key points:** yes at once, what it did, what you did, offer a proof.

**Say it like this:** "Yes, an AI coding agent wrote most of the code. I decided what to build and what not, set the rules, and wanted a proof for each step, not just green tests. And I went through every part until I could explain it. Pick any file, and I'll tell you why it is there and what breaks without it. The order cancellation I wrote by myself, without AI."

**Two sentences must first become true.** "I went through every part" is true when you can answer the questions of all phases without notes. The last one is true when you did point 5 in [how to practise](presenting-the-project.md#how-to-practise). Until then, say: "I know the order flow and the payments well. Other parts I still have to look up."

**Weak answer:** "Only a little, for small things." The history of the repository shows about 100 commits in two days. Nobody types that fast, and then they stop believing the rest too.

### 2. You have 100 commits in two days. How?

**Say it like this:** "The agent wrote the code, and it works fast. Understanding it took me much longer than writing it took the agent. That is why each phase has a learning note and a list of questions: I work through those, and I repeat the experiments myself."

**Weak answer:** "I had it on my computer before and cleaned up the history."

### 3. You have no professional Java experience. Why should we take you?

**Say it like this:** "That is right, my job so far was React and Next.js. So I know the other side of each API: what a bad error message does to a frontend, or why an answer must say if a retry is safe. Now I have learned the backend side on one system with the hard parts in it. I still have to learn how a team runs Java in production over years, and I say that openly."

**Weak answer:** "Java is easy if you know TypeScript."

### 4. Has anybody ever used it?

**Say it like this:** "No. There are no real customers and no real money. Payment and email are stand-ins. I tested it with scripts that behave like customers, on my laptop. So I can tell you how it behaves when parts die. I can't tell you what real people do with it."

**Weak answer:** "It is production-ready."

### 5. Why microservices for such a small shop?

**Say it like this:** "For the shop alone, it is the wrong choice. One program with clear modules would be cheaper and easier to debug. I wrote that down as my first decision. I wanted to learn the problems that come with separation: messages that arrive twice, a service that is down, data in several places. In a real job I would start with one program."

**Weak answer:** "Because microservices scale better."

## About the technology

### 6. What stops you from going live tomorrow?

**Key points:** know the order of importance, most dangerous first.

**Say it like this:** "Five things, and I would do them in this order. First backups, because lost data does not come back. Then encryption and logins for Kafka and between the services. Then a real Keycloak with its own database. Then a real payment provider with refunds. And last a place to run it, with more than one machine. The code is not the main problem. The parts around it are."

**Weak answer:** "Nothing, all tests are green."

### 7. A customer wants to cancel, or wants their money back. What does your system do?

**Say it like this:** "Nothing yet, that is missing. Only the system itself cancels, when the stock is gone or the card is refused. I would add it to the order service, because it already leads the process. Before the payment it is simple: cancel and release the stock. After the payment we need a refund as a new step, with its own key, so that nobody gets money back twice. The dangerous case is a customer who cancels while the payment is running. Then the order must wait for the result of the payment and decide after that."

**Weak answer:** "The admin changes it in the database."

### 8. Kafka has no password. What can happen?

**Say it like this:** "Whoever reaches Kafka can write a message such as 'payment succeeded', and Order would believe it. In Kubernetes only five services can reach it, so an attacker has to be inside one of them first. That is one wall, and I would want two. I would add encryption and a login for each service, and allow each one to write only to its own topics."

**Weak answer:** "It is inside the network, so it is safe."

### 9. Your topics have one copy, on one broker. What do you lose if its disk dies?

**Say it like this:** "All messages that nobody has read yet. Those orders would stay pending. The outbox does not help, because a sent message is deleted from it. An alert would tell me that orders are stuck, and the orders themselves are safe in Postgres, so I could create the messages again from them. I have no tool for that yet. In production I would use three brokers and wait until two have the message."

**Weak answer:** "Kafka never loses messages."

### 10. How do you change a database table while the old version is still running?

**Say it like this:** "In small steps, and that is a gap in my checks. During an update, both versions use the same table for a moment. So I would never rename a column directly. First I add the new one, then both versions write to both, then I move the old data, and only in a later release I remove the old column. My pipeline does not check this. It tests each version alone."

**Weak answer:** "Flyway does the migration." It runs the script. It does not know that an old copy still needs the old column.

### 11. Does it scale? What breaks first?

**Say it like this:** "On my laptop, about 95 orders per second went through to the end. For a small shop that is a lot. The first limit is the job that sends the messages. It waits for Kafka after each one, which keeps the order but costs speed. Then the database connections: each new copy needs some, and Postgres has a fixed number. Reading products is not the problem, that was about 5,000 per second. I measured everything on one machine, so in a data center the numbers will be different."

**Weak answer:** "With Kubernetes it scales automatically."

### 12. What about personal data?

**Say it like this:** "There is not enough protection yet. The email address travels in a Kafka message and stays there for seven days. If a customer asks us to delete their data, I have no function for that. I would send only the customer id and let Notification ask for the address, or shorten how long Kafka keeps the messages. The good part: we never see card numbers. The provider has them, and we only get a reference."

**Weak answer:** "We don't store anything important."

### 13. What was your biggest mistake in this project?

**Say it like this:** "A check that checked nothing. I added a security scan for the images. It had not read them at all, and a quiet option hid the error. Since then I let each new check fail once before I trust it. When the scan really worked, it found two critical weaknesses on the first run."

**Weak answer:** "I am too much of a perfectionist."

## The short list

Know these by heart. If somebody asks for a gap, choose one that you can talk about.

| Missing | What I would do |
|---|---|
| Cloud | Phase 9, on AWS |
| Backups | A managed Postgres with a daily copy, and try to restore it once a month |
| Encryption and logins inside | TLS, and a login for each service at Kafka |
| Refund and cancel | New steps in the saga, with their own keys |
| Screen for payments that need a person | A small admin page. Today there is only an alert |
| Dead letter messages | A tool to look at them and send them again. Today this is done by hand |
| Deleting personal data | A request that each service answers for its own data |
| Check that a database change fits the old version | Run the old version's tests against the new tables |
| Frontend | A storefront. I come from React, so this is the easy part for me |
