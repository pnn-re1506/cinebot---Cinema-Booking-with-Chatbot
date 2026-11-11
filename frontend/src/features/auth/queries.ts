import type { Query, QueryClient } from "@tanstack/react-query";

/** Prefix for member data. Later tasks should key account queries with `['me', ...]`. */
export const userScopedQueryKey = ["me"] as const;

function isUserScopedQuery(query: Query): boolean {
  if (query.queryKey[0] === userScopedQueryKey[0]) {
    return true;
  }
  const meta = query.meta as { userScoped?: boolean } | undefined;
  return meta?.userScoped === true;
}

export async function clearUserScopedQueries(queryClient: QueryClient): Promise<void> {
  await queryClient.cancelQueries({ predicate: isUserScopedQuery });
  await queryClient.invalidateQueries({ predicate: isUserScopedQuery });
  queryClient.removeQueries({ predicate: isUserScopedQuery });
}
