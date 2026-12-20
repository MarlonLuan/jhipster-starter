import { IDepartment } from 'app/entities/department/department.model';
import { IEmployee } from 'app/entities/employee/employee.model';
import { Language } from 'app/entities/enumerations/language.model';
import { IJob } from 'app/entities/job/job.model';

export interface IJobHistory {
  id: string;
  startDate?: string | null;
  endDate?: string | null;
  language?: keyof typeof Language | null;
  job?: Pick<IJob, 'id'> | null;
  department?: Pick<IDepartment, 'id'> | null;
  employee?: Pick<IEmployee, 'id'> | null;
}

// The fields of the id of the jobHistory, which identify it.
export type JobHistoryKey = Pick<IJobHistory, 'id'>;

export type NewJobHistory = Omit<IJobHistory, 'id'> & { id: null };
