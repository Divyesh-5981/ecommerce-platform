const MOST_ANSWERS = 500;

type Load<Question, Answer> = (question: Question, guestAddress?: string) => Promise<Answer>;

/**
 * Keeps answers that are the same for everyone. The address of the guest is not part of the key, so
 * all share one answer, but only the guest who causes a real request pays for it at the gateway.
 */
export function keepFor<Question, Answer>(
  seconds: number,
  load: Load<Question, Answer>,
  now: () => number = Date.now,
): Load<Question, Answer> {
  const kept = new Map<string, { answer: Answer; until: number }>();

  return async (question, guestAddress) => {
    const key = JSON.stringify(question);
    const known = kept.get(key);
    if (known && known.until > now()) {
      return known.answer;
    }
    const answer = await load(question, guestAddress);
    kept.delete(key);
    kept.set(key, { answer, until: now() + seconds * 1_000 });
    const [oldest] = kept.keys();
    if (kept.size > MOST_ANSWERS && oldest !== undefined) {
      kept.delete(oldest);
    }
    return answer;
  };
}
