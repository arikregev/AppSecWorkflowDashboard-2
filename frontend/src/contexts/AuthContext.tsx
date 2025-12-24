import { createContext, useContext, useState, useEffect, type ReactNode } from 'react';
import type { AuthContextType, AuthState, User } from '@/types/auth';
import { appConfig } from '@/config/app.config';

const initialState: AuthState = {
  isAuthenticated: false,
  isLoading: true,
  user: null,
  accessToken: null,
  error: null,
};

const AuthContext = createContext<AuthContextType | undefined>(undefined);

// Mock user for development - replace with actual OIDC flow
const mockUser: User = {
  id: 'user-001',
  email: 'developer@company.com',
  name: 'Dev User',
  groups: ['appsec-admins', '123456-appsec-workflows', '789012-appsec-workflows'],
};

export function AuthProvider({ children }: { children: ReactNode }) {
  const [state, setState] = useState<AuthState>(initialState);

  useEffect(() => {
    // Check for existing session in localStorage
    const initAuth = async () => {
      try {
        await new Promise(resolve => setTimeout(resolve, 300));
        
        const storedAuth = localStorage.getItem('workflow_auth');
        if (storedAuth) {
          const parsed = JSON.parse(storedAuth);
          setState({
            isAuthenticated: true,
            isLoading: false,
            user: parsed.user,
            accessToken: parsed.accessToken,
            error: null,
          });
        } else {
          // In dev mode, use mock user if no stored auth
          const isDev = import.meta.env.DEV || import.meta.env.VITE_OIDC_ENABLED === 'false';
          if (isDev) {
            const mockAuth = {
              user: mockUser,
              accessToken: 'mock-token',
            };
            setState({
              isAuthenticated: true,
              isLoading: false,
              user: mockUser,
              accessToken: 'mock-token',
              error: null,
            });
            // Store mock auth for consistency
            localStorage.setItem('workflow_auth', JSON.stringify(mockAuth));
          } else {
            setState({
              isAuthenticated: false,
              isLoading: false,
              user: null,
              accessToken: null,
              error: null,
            });
          }
        }
      } catch (error) {
        console.error('Auth initialization error:', error);
        // In dev mode, fallback to mock user
        const isDev = import.meta.env.DEV || import.meta.env.VITE_OIDC_ENABLED === 'false';
        if (isDev) {
          const mockAuth = {
            user: mockUser,
            accessToken: 'mock-token',
          };
          setState({
            isAuthenticated: true,
            isLoading: false,
            user: mockUser,
            accessToken: 'mock-token',
            error: null,
          });
          localStorage.setItem('workflow_auth', JSON.stringify(mockAuth));
        } else {
          setState({
            isAuthenticated: false,
            isLoading: false,
            user: null,
            accessToken: null,
            error: 'Authentication failed',
          });
        }
      }
    };

    initAuth();
  }, []);

  const login = () => {
    // In production, redirect to PingFederate authorization endpoint
    const { authority, clientId, redirectUri, scope } = appConfig.auth.oidc;
    const authUrl = `${authority}/authorize?client_id=${clientId}&redirect_uri=${encodeURIComponent(redirectUri)}&scope=${encodeURIComponent(scope)}&response_type=code`;
    
    console.log('Redirecting to OIDC provider:', authUrl);
    // Uncomment the line below in production to enable actual OIDC redirect:
    // window.location.href = authUrl;
    
    // For development, simulate login with mock user
    const authData = {
      user: mockUser,
      accessToken: 'mock-access-token',
    };
    localStorage.setItem('workflow_auth', JSON.stringify(authData));
    
    setState({
      isAuthenticated: true,
      isLoading: false,
      user: mockUser,
      accessToken: 'mock-access-token',
      error: null,
    });
  };

  const logout = () => {
    localStorage.removeItem('workflow_auth');
    setState({
      isAuthenticated: false,
      isLoading: false,
      user: null,
      accessToken: null,
      error: null,
    });
  };

  const hasAdminAccess = (): boolean => {
    if (!state.user) return false;
    return appConfig.auth.adminGroups.some(group => 
      state.user!.groups.includes(group)
    );
  };

  const hasAccessToCSI = (csi: string): boolean => {
    if (!state.user) return false;
    if (hasAdminAccess()) return true;
    
    const csiGroup = appConfig.auth.csiGroupPattern.replace('{CSI}', csi);
    return state.user.groups.includes(csiGroup);
  };

  const getAccessibleCSIs = (): string[] | 'all' => {
    if (!state.user) return [];
    if (hasAdminAccess()) return 'all';
    
    // Extract CSI IDs from group names matching the pattern
    const pattern = appConfig.auth.csiGroupPattern;
    const prefix = pattern.split('{CSI}')[0];
    const suffix = pattern.split('{CSI}')[1];
    
    return state.user.groups
      .filter(group => group.startsWith(prefix) && group.endsWith(suffix))
      .map(group => group.slice(prefix.length, group.length - suffix.length));
  };

  return (
    <AuthContext.Provider 
      value={{ 
        ...state, 
        login, 
        logout, 
        hasAccessToCSI, 
        hasAdminAccess,
        getAccessibleCSIs,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const context = useContext(AuthContext);
  if (context === undefined) {
    throw new Error('useAuth must be used within an AuthProvider');
  }
  return context;
}
