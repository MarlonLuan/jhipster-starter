import { IDepartment } from 'app/entities/department/department.model';

export interface IEmployee {
  id: string;
  firstName?: string | null;
  lastName?: string | null;
  email?: string | null;
  phoneNumber?: string | null;
  hireDate?: string | null;
  salary?: number | null;
  commissionPct?: number | null;
  manager?: Pick<IEmployee, 'id'> | null;
  department?: Pick<IDepartment, 'id'> | null;
}

// The fields of the id of the employee, which identify it.
export type EmployeeKey = Pick<IEmployee, 'id'>;

export type NewEmployee = Omit<IEmployee, 'id'> & { id: null };
