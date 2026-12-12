import { ILocation } from 'app/entities/location/location.model';

export interface IDepartment {
  id: string;
  departmentName?: string | null;
  location?: Pick<ILocation, 'id'> | null;
}

// The fields of the id of the department, which identify it.
export type DepartmentKey = Pick<IDepartment, 'id'>;

export type NewDepartment = Omit<IDepartment, 'id'> & { id: null };
