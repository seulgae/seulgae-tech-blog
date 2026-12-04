import { createContext, useCallback, useContext, useEffect, useMemo, useState } from "react";
import { api } from "../api/client";

const AuthContext = createContext(null);

/**
 * 로그인한 관리자 정보를 화면 전체에 나눠 줍니다.
 * user: undefined(확인 중) | null(방문자) | { username }
 */
export function AuthProvider({ children }) {
  const [user, setUser] = useState(undefined);

  useEffect(() => {
    api.get("/api/auth/me").then(setUser).catch(() => setUser(null));
  }, []);

  const login = useCallback(async (username, password) => {
    const me = await api.post("/api/auth/login", { username, password });
    setUser(me);
    return me;
  }, []);

  const logout = useCallback(async () => {
    await api.post("/api/auth/logout");
    setUser(null);
  }, []);

  const value = useMemo(() => ({ user, login, logout }), [user, login, logout]);
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  return useContext(AuthContext);
}
