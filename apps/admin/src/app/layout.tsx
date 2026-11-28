import type { Metadata } from "next";
import { Fraunces, Nunito } from "next/font/google";

import { Sidebar } from "@/components/sidebar";

import "./globals.css";

const fraunces = Fraunces({
  variable: "--font-fraunces",
  subsets: ["latin"],
  weight: ["500", "700"],
});

const nunito = Nunito({
  variable: "--font-nunito",
  subsets: ["latin"],
  weight: ["400", "600", "700", "800"],
});

export const metadata: Metadata = {
  title: "keep·card admin",
  description: "Back office do keep-card",
};

export default function RootLayout({ children }: LayoutProps<"/">) {
  return (
    <html lang="pt-BR" className={`${fraunces.variable} ${nunito.variable} h-full antialiased`}>
      <body className="flex min-h-full flex-col font-sans md:flex-row">
        <Sidebar />
        <main className="flex min-w-0 flex-1 flex-col gap-6 px-6 py-9 md:px-10">{children}</main>
      </body>
    </html>
  );
}
