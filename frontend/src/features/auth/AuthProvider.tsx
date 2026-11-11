import { useQueryClient } from "@tanstack/react-query";
import { useState, type ReactNode } from "react";
import { AuthModal } from "./AuthModal";
import { beginBootstrap, installAuthBridge, setAuthQueryClient } from "./session";

export function AuthProvider({ children }: { children: ReactNode }) {
  const queryClient = useQueryClient();

  useState(() => {
    installAuthBridge();
    setAuthQueryClient(queryClient);
    beginBootstrap();
    return null;
  });

  return (
    <>
      {children}
      <AuthModal />
    </>
  );
}
