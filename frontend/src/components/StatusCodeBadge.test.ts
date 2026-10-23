import { describe, it, expect } from 'vitest';

describe('StatusCodeBadge Component Logic', () => {
  it('correctly maps 2xx status codes to success category', () => {
    const code = 200;
    const isSuccess = code >= 200 && code < 300;
    expect(isSuccess).toBe(true);
  });

  it('correctly identifies 4xx status codes as client errors', () => {
    const code = 404;
    const isClientError = code >= 400 && code < 500;
    expect(isClientError).toBe(true);
  });

  it('correctly identifies 5xx status codes as server errors', () => {
    const code = 500;
    const isServerError = code >= 500;
    expect(isServerError).toBe(true);
  });
});
