import { render } from "@testing-library/react";
import { MemoryRouter, Route, Routes } from "react-router-dom";
import App from "../App";
import { AuthProvider } from "../auth/AuthContext";

/** 주소 하나로 앱 전체를 그립니다. */
export function renderAt(path) {
  return render(
    <MemoryRouter initialEntries={[path]} future={{ v7_startTransition: true, v7_relativeSplatPath: true }}>
      <AuthProvider>
        <Routes><Route path="*" element={<App />} /></Routes>
      </AuthProvider>
    </MemoryRouter>,
  );
}
