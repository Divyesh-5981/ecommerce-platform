import { z } from 'zod';

import { ErrorCode as CartCode, Problem } from './generated/cart';
import { ErrorCode as CatalogCode } from './generated/catalog';
import { ErrorCode as InventoryCode } from './generated/inventory';
import { ErrorCode as OrderCode } from './generated/order';

const ErrorCode = z.union([CatalogCode, CartCode, OrderCode, InventoryCode]);

/** The last three are ours: the backend cannot tell us that it did not answer. */
export type FailureCode =
  | z.infer<typeof ErrorCode>
  | 'UNREACHABLE'
  | 'TIMED_OUT'
  | 'UNEXPECTED_ANSWER';

export interface FieldProblem {
  readonly field: string;
  readonly message: string;
}

interface Details {
  readonly status?: number | undefined;
  readonly fields?: readonly FieldProblem[] | undefined;
  /** Support finds the logs of exactly this request with it. */
  readonly traceId?: string | undefined;
  readonly retryAfterSeconds?: number | undefined;
  readonly cause?: unknown;
}

/** The only error that leaves the API client. Decide by its code and never by its message. */
export class ApiFailure extends Error {
  override readonly name = 'ApiFailure';
  readonly status: number | undefined;
  readonly fields: readonly FieldProblem[];
  readonly traceId: string | undefined;
  readonly retryAfterSeconds: number | undefined;

  constructor(
    readonly code: FailureCode,
    message: string,
    { status, fields = [], traceId, retryAfterSeconds, cause }: Details = {},
  ) {
    super(message, { cause });
    this.status = status;
    this.fields = fields;
    this.traceId = traceId;
    this.retryAfterSeconds = retryAfterSeconds;
  }
}

// A newer backend may send a code that we do not know yet. That must not hide the rest.
const AnyProblem = Problem.extend({ code: z.string() });

/** Something between us and the backend may answer too, and it does not know our format. */
export async function failureFrom(response: Response): Promise<ApiFailure> {
  const { status } = response;
  const retryAfterSeconds = readSeconds(response.headers.get('retry-after'));
  const problem = AnyProblem.safeParse(await response.json().catch(() => undefined)).data;
  const code = ErrorCode.safeParse(problem?.code).data ?? 'UNEXPECTED_ANSWER';
  return new ApiFailure(code, problem?.detail ?? `The backend answered ${status}`, {
    status,
    fields: problem?.errors,
    traceId: problem?.traceId,
    retryAfterSeconds,
  });
}

function readSeconds(header: string | null): number | undefined {
  return header !== null && /^\d+$/.test(header) ? Number(header) : undefined;
}
