import { Suspense } from "react";

import { AdminMenu, AdminMenuFallback } from "@/components/admin-menu";
import { Sidebar } from "@/components/sidebar";

export default function DashboardLayout({ children }: { children: React.ReactNode }) {
  return (
    <div className="flex min-h-screen flex-col md:flex-row">
      <Sidebar>
        <Suspense fallback={<AdminMenuFallback />}>
          <AdminMenu />
        </Suspense>
      </Sidebar>
      <main className="flex min-w-0 flex-1 flex-col gap-6 px-6 py-9 md:px-10">{children}</main>
    </div>
  );
}
