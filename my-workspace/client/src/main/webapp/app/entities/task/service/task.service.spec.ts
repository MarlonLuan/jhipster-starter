import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';

import { ITask } from '../task.model';
import { sampleWithFullData, sampleWithNewData, sampleWithPartialData, sampleWithRequiredData } from '../task.test-samples';

import { TaskService, TasksService } from './task.service';

const requireRestSample: ITask = {
  ...sampleWithRequiredData,
};

describe('Task Service', () => {
  let service: TaskService;
  let httpMock: HttpTestingController;
  let expectedResult: ITask | ITask[] | boolean | null;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClientTesting()],
    });
    expectedResult = null;
    service = TestBed.inject(TaskService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  describe('Service methods', () => {
    it('should find an element', () => {
      const returnedFromService = { ...requireRestSample };
      const expected = { ...sampleWithRequiredData };

      service.find('ca341530-545c-46df-8582-8232c8c59bdb').subscribe(resp => (expectedResult = resp));

      const req = httpMock.expectOne({ method: 'GET' });
      req.flush(returnedFromService);
      expect(expectedResult).toMatchObject(expected);
    });

    it('should send the key of the task as the segments of its url', () => {
      service.find('ca341530-545c-46df-8582-8232c8c59bdb').subscribe();

      const req = httpMock.expectOne({ method: 'GET' });
      expect(req.request.url).toContain('ca341530-545c-46df-8582-8232c8c59bdb');
    });

    it('should create a Task', () => {
      const entity = { ...sampleWithNewData };
      const returnedFromService = { ...requireRestSample };
      const expected = { ...sampleWithRequiredData };

      service.create(entity).subscribe(resp => (expectedResult = resp));

      const req = httpMock.expectOne({ method: 'POST' });
      req.flush(returnedFromService);
      expect(expectedResult).toMatchObject(expected);
    });

    it('should update a Task', () => {
      const entity = { ...sampleWithRequiredData };
      const returnedFromService = { ...requireRestSample };
      const expected = { ...sampleWithRequiredData };

      service.update(entity).subscribe(resp => (expectedResult = resp));

      const req = httpMock.expectOne({ method: 'PUT' });
      req.flush(returnedFromService);
      expect(expectedResult).toMatchObject(expected);
    });

    it('should return a list of Task', () => {
      const returnedFromService = { ...requireRestSample };

      const expected = { ...sampleWithRequiredData };

      service.query().subscribe(resp => (expectedResult = resp.body));

      const req = httpMock.expectOne({ method: 'GET' });
      req.flush([returnedFromService]);
      expect(expectedResult).toMatchObject([expected]);
    });

    it('should delete a Task', () => {
      service.delete('ca341530-545c-46df-8582-8232c8c59bdb').subscribe();

      const requests = httpMock.match({ method: 'DELETE' });
      expect(requests).toHaveLength(1);
    });

    describe('addTaskToCollectionIfMissing', () => {
      it('should add a Task to an empty array', () => {
        const entity = sampleWithRequiredData;
        expectedResult = service.addTaskToCollectionIfMissing([], entity);
        expect(expectedResult).toEqual([entity]);
      });

      it('should not add a Task to an array that contains it', () => {
        const entity = sampleWithRequiredData;
        const entityCollection: ITask[] = [
          {
            ...entity,
          },
          sampleWithPartialData,
        ];
        expectedResult = service.addTaskToCollectionIfMissing(entityCollection, entity);
        expect(expectedResult).toHaveLength(2);
      });

      it("should add a Task to an array that doesn't contain it", () => {
        const entity = sampleWithRequiredData;
        const entityCollection: ITask[] = [sampleWithPartialData];
        expectedResult = service.addTaskToCollectionIfMissing(entityCollection, entity);
        expect(expectedResult).toHaveLength(2);
        expect(expectedResult).toContain(entity);
      });

      it('should add only unique Task to an array', () => {
        const entityArray: ITask[] = [sampleWithRequiredData, sampleWithPartialData, sampleWithFullData];
        const entityCollection: ITask[] = [sampleWithRequiredData];
        expectedResult = service.addTaskToCollectionIfMissing(entityCollection, ...entityArray);
        expect(expectedResult).toHaveLength(3);
      });

      it('should accept varargs', () => {
        const entity = sampleWithRequiredData;
        const entity2 = sampleWithPartialData;
        expectedResult = service.addTaskToCollectionIfMissing([], entity, entity2);
        expect(expectedResult).toEqual([entity, entity2]);
      });

      it('should accept null and undefined values', () => {
        const entity = sampleWithRequiredData;
        expectedResult = service.addTaskToCollectionIfMissing([], null, entity, undefined);
        expect(expectedResult).toEqual([entity]);
      });

      it('should return initial array if no Task is added', () => {
        const entityCollection: ITask[] = [sampleWithRequiredData];
        expectedResult = service.addTaskToCollectionIfMissing(entityCollection, undefined, null);
        expect(expectedResult).toEqual(entityCollection);
      });
    });

    describe('compareTask', () => {
      it('should return true if both entities are null', () => {
        const entity1 = null;
        const entity2 = null;

        const compareResult = service.compareTask(entity1, entity2);

        expect(compareResult).toBe(true);
      });

      it('should return false if one entity is null', () => {
        const entity1 = { id: 'ca341530-545c-46df-8582-8232c8c59bdb' };
        const entity2 = null;

        const compareResult1 = service.compareTask(entity1, entity2);
        const compareResult2 = service.compareTask(entity2, entity1);

        expect(compareResult1).toBe(false);
        expect(compareResult2).toBe(false);
      });

      it('should return false if primaryKey differs', () => {
        const entity1 = { id: 'ca341530-545c-46df-8582-8232c8c59bdb' };
        const entity2 = { id: '59358286-4c96-4301-945b-e60ba7cd5403' };

        const compareResult1 = service.compareTask(entity1, entity2);
        const compareResult2 = service.compareTask(entity2, entity1);

        expect(compareResult1).toBe(false);
        expect(compareResult2).toBe(false);
      });

      it('should return true if primaryKey matches', () => {
        const entity1 = { id: 'ca341530-545c-46df-8582-8232c8c59bdb' };
        const entity2 = { id: 'ca341530-545c-46df-8582-8232c8c59bdb' };

        const compareResult1 = service.compareTask(entity1, entity2);
        const compareResult2 = service.compareTask(entity2, entity1);

        expect(compareResult1).toBe(true);
        expect(compareResult2).toBe(true);
      });
    });
  });

  describe('TasksService', () => {
    it('should list the tasks of the params', async () => {
      const tasksService = TestBed.inject(TasksService);
      tasksService.tasksParams.set({ page: 0 });
      TestBed.tick();

      httpMock.expectOne({ method: 'GET' }).flush([requireRestSample]);

      await vi.waitFor(() => {
        TestBed.tick();
        expect(tasksService.tasks()).toMatchObject([sampleWithRequiredData]);
      });
    });
  });

  afterEach(() => {
    httpMock.verify();
  });
});
