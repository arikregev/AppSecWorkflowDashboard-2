export interface User {
  id: string;
  email: string;
  name: string;
  groups: string[];
}

export interface AuthState {
  isAuthenticated: boolean;
  isLoading: boolean;
  user: User | null;
  accessToken: string | null;
  error: string | null;
}

export interface OIDCTokenPayload {
  sub: string;
  email: string;
  name: string;
  groups: string[];
  exp: number;
  iat: number;
}

export interface AuthContextType extends AuthState {
  login: () => void;
  logout: () => void;
  hasAccessToCSI: (csi: string) => boolean;
  hasAdminAccess: () => boolean;
  getAccessibleCSIs: () => string[] | 'all';
}
