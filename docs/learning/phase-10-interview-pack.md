# Phase 10: what we built and why

Nothing in the shop changed in this phase. We made its claims provable, and wrote down how to talk about them.

## 10.1 A number that anyone can check

The best line for the resume was "thousands of orders, and nothing got lost". But the test behind it was a throwaway script that was not in the repository. A number that nobody can repeat is only a claim.

- **What:** `OrderStorm`, started with `scripts/storm.sh`. The [testing page](../architecture/testing.md#the-storm) explains it.
- **How it works:** it is like an inventory count at night. During the day, everybody sells and things fall over. In the evening you close the doors, count the shelves, the cash and the receipts, and they must agree.
- **Why compare five places?** Each one alone looks fine. A customer who paid twice has a correct order and a correct payment with us. Only the list of the provider shows the second charge.
- **Why may the test read the databases,** when no service may? A bookkeeper looks at all books. That is their job. The shop itself never does it.
- **Best practice in production?** The comparison, yes. Shops compare their payments with the provider's list every day. This is called reconciliation. Breaking things on purpose is called chaos testing. Larger companies do it, with a way to stop at once.

| Mistake | What happened | Better |
|---|---|---|
| The test only looked at payments that we know | It could not see a charge without a payment. That is exactly what a wrong key makes | Also ask: what is in their list, but not in ours? |
| We broke the code and the test stayed green | The broken version was not running. We had hidden the output of the command that starts it | Check that the broken version really runs. The payment table showed it |
| The storm ended while Payment was dead | Nobody started it again, so all orders waited | The test now repairs everything before it counts |

- **Interview angle:** "How do you know that your system loses nothing?" Most people say "we have tests". Say what you compare, and that you saw the comparison fail.

## 10.2 and 10.3 Talking about it

- **What:** [resume lines and two talks](../interview/presenting-the-project.md), and [the uncomfortable questions](../interview/gaps-and-weaknesses.md).
- **We checked each sentence against the code.** One was wrong: it said that one SQL update decides who gets the last item. In truth, a locked row does. An interviewer who opens `StockRepository` would have seen it.
- **Common mistake:** to learn the text by heart. One question in between, and you are lost. Learn the order of the parts, and repeat the experiments.

## 10.4 The README

A hiring manager gives it three minutes or less. So it starts with what the project is, one proof and one picture. How to run it comes later, because most readers never do.
