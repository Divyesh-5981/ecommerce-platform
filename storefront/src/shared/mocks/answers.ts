import { HttpResponse } from 'msw';
import type { z } from 'zod';

import type { FailureCode, FieldProblem } from '@/shared/api/failure';

const NUMBERS = new Set(['page', 'size', 'minPrice', 'maxPrice']);

/** The same format as in Java. Throw it, and it becomes the answer. */
export function problem(
  status: number,
  code: FailureCode,
  detail: string,
  errors?: readonly FieldProblem[],
): Response {
  return HttpResponse.json(
    { status, code, detail, ...(errors && { errors }) },
    { status, headers: { 'content-type': 'application/problem+json' } },
  );
}

export function page<T>(all: readonly T[], { page: number = 0, size = 20 }) {
  return {
    items: all.slice(number * size, (number + 1) * size),
    page: number,
    size,
    totalItems: all.length,
    totalPages: Math.ceil(all.length / size),
  };
}

/** Java refuses a word where a number belongs before it looks at any rule. */
export function readQuery<T>(request: Request, schema: z.ZodType<T>): T {
  const query = Object.fromEntries(
    [...new URL(request.url).searchParams].map(([name, value]) => [
      name,
      NUMBERS.has(name) ? Number(value) : value,
    ]),
  );
  const result = schema.safeParse(query);
  if (result.success) {
    return result.data;
  }
  const unreadable = result.error.issues.find(({ code }) => /^invalid_(type|value)$/.test(code));
  throw unreadable
    ? problem(400, 'BAD_REQUEST', `Failed to convert '${unreadable.path.join('.')}'`)
    : invalid(result.error);
}

export async function readBody<T>(request: Request, schema: z.ZodType<T>): Promise<T> {
  const result = schema.safeParse(await request.json());
  if (result.success) {
    return result.data;
  }
  throw invalid(result.error);
}

function invalid({ issues }: z.ZodError): Response {
  return problem(
    400,
    'VALIDATION_FAILED',
    'Request validation failed',
    issues.map(({ path, message }) => ({ field: path.join('.'), message })),
  );
}

export function requireId(id: unknown): string {
  if (typeof id !== 'string' || !/^[\da-f]{8}(-[\da-f]{4}){3}-[\da-f]{12}$/i.test(id)) {
    throw problem(400, 'BAD_REQUEST', `Failed to convert 'id'`);
  }
  return id.toLowerCase();
}

export function readIds(request: Request): string[] {
  const ids = new URL(request.url).searchParams.getAll('ids');
  if (ids.length === 0) {
    throw problem(400, 'BAD_REQUEST', "Required parameter 'ids' is not present.");
  }
  if (ids.length > 50) {
    throw problem(400, 'VALIDATION_FAILED', 'Request validation failed', [
      { field: 'ids', message: 'size must be between 1 and 50' },
    ]);
  }
  return [...new Set(ids.map(requireId))].toSorted();
}
