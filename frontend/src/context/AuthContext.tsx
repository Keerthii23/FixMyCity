import { createContext, useContext, useMemo, useState, type ReactNode } from "react";
import type { AuthResponse, AuthUser } from "../services/authService";

interface AuthContextValue {
  accessToken: string | null;
  user: AuthUser | null;
  authenticate: (response: AuthResponse) => void;
  signOut: () => void;
}

const AuthContext = createContext<AuthContextValue | undefined>(undefined);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [session, setSession] = useState<{ accessToken: string; user: AuthUser } | null>(null);

  const value = useMemo<AuthContextValue>(() => ({
    accessToken: session?.accessToken ?? null,
    user: session?.user ?? null,
    authenticate: (response) => setSession({
      accessToken: response.accessToken,
      user: response.user
    }),
    signOut: () => setSession(null)
  }), [session]);

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthContextValue {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error("useAuth must be used inside AuthProvider.");
  }
  return context;
}
