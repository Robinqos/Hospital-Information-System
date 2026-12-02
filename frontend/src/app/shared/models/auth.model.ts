export type Role =
| 'ADMIN'
| 'DOCTOR'
| 'NURSE'
| 'RECEPTIONIST'
| 'PATIENT'
| 'PHARMACIST';

export interface LoginRequest {
  username: string;
  password: string;
}

export interface LoginResponse {
  token: string;
  username: string;
  role: Role;
}

export interface UserResponse {
  id: number;
  username: string;
  firstName: string;
  lastName: string;
  role: Role;
}
