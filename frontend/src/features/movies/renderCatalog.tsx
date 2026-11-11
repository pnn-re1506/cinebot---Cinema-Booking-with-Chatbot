import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { render } from "@testing-library/react";
import { createMemoryRouter, RouterProvider } from "react-router";
import { CinemaPage } from "@/pages/CinemaPage";
import { HomePage } from "@/pages/HomePage";
import { MovieDetailPage } from "@/pages/MovieDetailPage";

export function renderCatalog(path: string): ReturnType<typeof render> {
  installPointerPolyfills();
  const client = new QueryClient({
    defaultOptions: { queries: { retry: false, gcTime: 0, staleTime: 0 } },
  });
  const router = createMemoryRouter(
    [
      { path: "/", element: <HomePage /> },
      { path: "/movies/:slug", element: <MovieDetailPage /> },
      { path: "/cinema", element: <CinemaPage /> },
    ],
    { initialEntries: [path] },
  );
  return render(
    <QueryClientProvider client={client}>
      <RouterProvider router={router} />
    </QueryClientProvider>,
  );
}

function installPointerPolyfills(): void {
  const prototype = HTMLElement.prototype;
  if (typeof prototype.hasPointerCapture !== "function") {
    prototype.hasPointerCapture = () => false;
  }
  if (typeof prototype.setPointerCapture !== "function") {
    prototype.setPointerCapture = () => undefined;
  }
  if (typeof prototype.releasePointerCapture !== "function") {
    prototype.releasePointerCapture = () => undefined;
  }
  if (typeof Element.prototype.scrollIntoView !== "function") {
    Element.prototype.scrollIntoView = () => undefined;
  }
}
