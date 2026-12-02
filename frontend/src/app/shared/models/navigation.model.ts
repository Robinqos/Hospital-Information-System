import { Role } from './auth.model';

export interface NavigationItem {
  label: string;
  path: string;
  roles: Role[];
}
