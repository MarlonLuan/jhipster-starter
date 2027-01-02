export interface ITask {
  id: string;
  title?: string | null;
  description?: string | null;
}

// The fields of the id of the task, which identify it.
export type TaskKey = Pick<ITask, 'id'>;

export type NewTask = Omit<ITask, 'id'> & { id: null };
