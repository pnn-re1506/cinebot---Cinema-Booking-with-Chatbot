import { create } from "zustand";
import type { Schemas } from "@/lib/api/types";
import { type AuthStatus, type AuthTab, type AuthUser, sanitizeInternalPath, toAuthUser } from "./model";

export interface AuthState {
  status: AuthStatus;
  accessToken: string | null;
  user: AuthUser | null;
  modalOpen: boolean;
  modalTab: AuthTab;
  returnTo: string | null;
  applySession: (accessToken: string, profile: Schemas["Me"]) => void;
  rememberAccessToken: (accessToken: string) => void;
  clearSession: () => void;
}

export const initialAuthState = {
  status: "idle" as const,
  accessToken: null as string | null,
  user: null as AuthUser | null,
  modalOpen: false,
  modalTab: "login" as const,
  returnTo: null as string | null,
};

export const useAuthStore = create<AuthState>((set) => ({
  ...initialAuthState,
  applySession: (accessToken, profile) => {
    set({
      status: "authenticated",
      accessToken,
      user: toAuthUser(profile),
    });
  },
  rememberAccessToken: (accessToken) => {
    set({ accessToken });
  },
  clearSession: () => {
    set({
      status: "anonymous",
      accessToken: null,
      user: null,
    });
  },
}));

export const selectAuthStatus = (state: AuthState): AuthStatus => state.status;
export const selectAuthUser = (state: AuthState): AuthUser | null => state.user;
export const selectAccessToken = (state: AuthState): string | null => state.accessToken;

export function useAuthStatus(): AuthStatus {
  return useAuthStore(selectAuthStatus);
}

export function useAuthUser(): AuthUser | null {
  return useAuthStore(selectAuthUser);
}

export function useAccessToken(): string | null {
  return useAuthStore(selectAccessToken);
}

export function openAuthModal(tab: AuthTab = "login", options?: { returnTo?: string }): void {
  useAuthStore.setState({
    modalOpen: true,
    modalTab: tab,
    returnTo: sanitizeInternalPath(options?.returnTo),
  });
}

export function closeAuthModal(): void {
  useAuthStore.setState({ modalOpen: false, returnTo: null });
}

export function setAuthModalTab(tab: AuthTab): void {
  useAuthStore.setState({ modalTab: tab });
}

export function useAuthModal(): {
  isOpen: boolean;
  tab: AuthTab;
  open: typeof openAuthModal;
  close: typeof closeAuthModal;
} {
  const isOpen = useAuthStore((state) => state.modalOpen);
  const tab = useAuthStore((state) => state.modalTab);
  return { isOpen, tab, open: openAuthModal, close: closeAuthModal };
}
