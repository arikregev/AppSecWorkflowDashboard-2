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
    // Check authentication status with backend
    const initAuth = async () => {
      try {
        setState(prev => ({ ...prev, isLoading: true }));

        // Check if OIDC is enabled (via environment or config)
        const isDev = import.meta.env.DEV || import.meta.env.VITE_OIDC_ENABLED === 'false';
        
        if (isDev) {
          // In dev mode, use mock user if OIDC is disabled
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
          return;
        }

        // In production, check with backend
        const apiBaseUrl = appConfig.api.baseUrl;
        const response = await fetch(`${apiBaseUrl}/auth/user`, {
          method: 'GET',
          credentials: 'include', // Include session cookies
          headers: {
            'Content-Type': 'application/json',
          },
        });

        if (response.ok) {
          const userData = await response.json();
          setState({
            isAuthenticated: true,
            isLoading: false,
            user: userData,
            accessToken: null, // No token needed with session cookies
            error: null,
          });
          // Store user info in localStorage for quick access
          localStorage.setItem('workflow_auth', JSON.stringify({ user: userData }));
        } else if (response.status === 401) {
          // Not authenticated
          setState({
            isAuthenticated: false,
            isLoading: false,
            user: null,
            accessToken: null,
            error: null,
          });
          localStorage.removeItem('workflow_auth');
        } else {
          throw new Error(`Failed to check authentication: ${response.status}`);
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
            error: error instanceof Error ? error.message : 'Authentication failed',
          });
        }
      }
    };

    initAuth();
  }, []);

  const login = () => {
    // Check if OIDC is enabled
    const isDev = import.meta.env.DEV || import.meta.env.VITE_OIDC_ENABLED === 'false';
    
    if (isDev) {
      // In dev mode, simulate login with mock user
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
      return;
    }

    // In production, redirect to backend login endpoint
    // Backend will handle redirecting to PingFederate
    const apiBaseUrl = appConfig.api.baseUrl;
    const redirectUri = encodeURIComponent(window.location.origin + '/auth/callback');
    const loginUrl = `${apiBaseUrl}/auth/login?redirect_uri=${redirectUri}`;
    
    console.log('Redirecting to backend login:', loginUrl);
    window.location.href = loginUrl;
  };

  const logout = async () => {
    // Check if OIDC is enabled
    const isDev = import.meta.env.DEV || import.meta.env.VITE_OIDC_ENABLED === 'false';
    
    if (!isDev) {
      // In production, call backend logout endpoint
      try {
        const apiBaseUrl = appConfig.api.baseUrl;
        const redirectUri = encodeURIComponent(window.location.origin);
        await fetch(`${apiBaseUrl}/auth/logout?redirect_uri=${redirectUri}`, {
          method: 'POST',
          credentials: 'include', // Include session cookies
          headers: {
            'Content-Type': 'application/json',
          },
        });
      } catch (error) {
        console.error('Logout error:', error);
        // Continue with local cleanup even if backend call fails
      }
    }

    // Clear local state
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
