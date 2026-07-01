import { Header } from './Header'

export function Layout({ children }) {
  return (
    <div className="min-h-screen bg-background flex flex-col">
      {/* CRT scanlines overlay */}
      <div className="fixed inset-0 pointer-events-none z-50 opacity-5">
        <div className="absolute inset-0 bg-[repeating-linear-gradient(0deg,transparent,transparent_2px,rgba(0,0,0,0.3)_2px,rgba(0,0,0,0.3)_4px)]" />
      </div>

      <Header />
      <main className="flex-1 container mx-auto px-4 py-6">
        {children}
      </main>
      <footer className="py-4 text-center text-text/50 border-t border-white/10">
        <p className="font-body text-sm">
          Texas Hold'em Poker &copy; 2026
        </p>
      </footer>
    </div>
  )
}