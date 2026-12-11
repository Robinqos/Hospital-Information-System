import { Role } from './auth.model';

export interface AdminUserResponse {
  id: number;
  personId: number;
  firstName: string;
  lastName: string;
  personalNumber: string | null;
  birthDate: string | null;
  email: string | null;
  phone: string | null;
  address: string | null;
  username: string;
  role: Role;
  enabled: boolean;
}

export interface CreateUserRequest {
  firstName: string;
  lastName: string;
  personalNumber: string | null;
  birthDate: string | null;
  email: string;
  phone: string | null;
  address: string | null;
  username: string;
  password: string;
  role: Role;
  enabled: boolean;
}

export interface UpdateUserRequest {
  firstName: string;
  lastName: string;
  personalNumber: string | null;
  birthDate: string | null;
  email: string;
  phone: string | null;
  address: string | null;
  role: Role;
}

export interface UpdateUserStatusRequest {
  enabled: boolean;
}

export interface ResetPasswordRequest {
  password: string;
}

export interface AdminUserFilters {
  search: string;
  role: Role | '';
  enabled: boolean | null;
  page: number;
  size: number;
}
