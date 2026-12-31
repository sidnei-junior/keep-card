import { logOut } from "@/app/login/actions";
import { requireAdmin } from "@/lib/auth";

export async function AdminMenu() {
  const admin = await requireAdmin();
  return (
    <div className="flex flex-col gap-2 rounded-xl bg-cream/10 p-3">
      {admin ? (
        <>
          <span className="text-sm text-cream/80">Conectado como</span>
          <span className="font-extrabold" data-testid="admin-name">
            {admin.name}
          </span>
          <span className="truncate text-sm text-cream/80">{admin.email}</span>
        </>
      ) : (
        <span className="text-sm text-cream/80">Não foi possível carregar sua conta.</span>
      )}
      <form action={logOut}>
        <button
          type="submit"
          className="mt-1 min-h-11 w-full rounded-full border border-cream/60 px-4 font-bold text-cream hover:bg-cream hover:text-sidebar"
        >
          Sair
        </button>
      </form>
    </div>
  );
}

export function AdminMenuFallback() {
  return <div className="min-h-32 rounded-xl bg-cream/10" aria-hidden="true" />;
}
