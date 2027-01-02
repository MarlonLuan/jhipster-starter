import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';

import { IEmployee } from '../employee.model';
import { sampleWithFullData, sampleWithNewData, sampleWithPartialData, sampleWithRequiredData } from '../employee.test-samples';

import { EmployeeService, EmployeesService } from './employee.service';

const requireRestSample: IEmployee = {
  ...sampleWithRequiredData,
};

describe('Employee Service', () => {
  let service: EmployeeService;
  let httpMock: HttpTestingController;
  let expectedResult: IEmployee | IEmployee[] | boolean | null;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClientTesting()],
    });
    expectedResult = null;
    service = TestBed.inject(EmployeeService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  describe('Service methods', () => {
    it('should find an element', () => {
      const returnedFromService = { ...requireRestSample };
      const expected = { ...sampleWithRequiredData };

      service.find('004a716c-7d58-420f-b029-f644967e1d69').subscribe(resp => (expectedResult = resp));

      const req = httpMock.expectOne({ method: 'GET' });
      req.flush(returnedFromService);
      expect(expectedResult).toMatchObject(expected);
    });

    it('should send the key of the employee as the segments of its url', () => {
      service.find('004a716c-7d58-420f-b029-f644967e1d69').subscribe();

      const req = httpMock.expectOne({ method: 'GET' });
      expect(req.request.url).toContain('004a716c-7d58-420f-b029-f644967e1d69');
    });

    it('should create a Employee', () => {
      const entity = { ...sampleWithNewData };
      const returnedFromService = { ...requireRestSample };
      const expected = { ...sampleWithRequiredData };

      service.create(entity).subscribe(resp => (expectedResult = resp));

      const req = httpMock.expectOne({ method: 'POST' });
      req.flush(returnedFromService);
      expect(expectedResult).toMatchObject(expected);
    });

    it('should update a Employee', () => {
      const entity = { ...sampleWithRequiredData };
      const returnedFromService = { ...requireRestSample };
      const expected = { ...sampleWithRequiredData };

      service.update(entity).subscribe(resp => (expectedResult = resp));

      const req = httpMock.expectOne({ method: 'PUT' });
      req.flush(returnedFromService);
      expect(expectedResult).toMatchObject(expected);
    });

    it('should return a list of Employee', () => {
      const returnedFromService = { ...requireRestSample };

      const expected = { ...sampleWithRequiredData };

      service.query().subscribe(resp => (expectedResult = resp.body));

      const req = httpMock.expectOne({ method: 'GET' });
      req.flush([returnedFromService]);
      expect(expectedResult).toMatchObject([expected]);
    });

    it('should delete a Employee', () => {
      service.delete('004a716c-7d58-420f-b029-f644967e1d69').subscribe();

      const requests = httpMock.match({ method: 'DELETE' });
      expect(requests).toHaveLength(1);
    });

    describe('addEmployeeToCollectionIfMissing', () => {
      it('should add a Employee to an empty array', () => {
        const entity = sampleWithRequiredData;
        expectedResult = service.addEmployeeToCollectionIfMissing([], entity);
        expect(expectedResult).toEqual([entity]);
      });

      it('should not add a Employee to an array that contains it', () => {
        const entity = sampleWithRequiredData;
        const entityCollection: IEmployee[] = [
          {
            ...entity,
          },
          sampleWithPartialData,
        ];
        expectedResult = service.addEmployeeToCollectionIfMissing(entityCollection, entity);
        expect(expectedResult).toHaveLength(2);
      });

      it("should add a Employee to an array that doesn't contain it", () => {
        const entity = sampleWithRequiredData;
        const entityCollection: IEmployee[] = [sampleWithPartialData];
        expectedResult = service.addEmployeeToCollectionIfMissing(entityCollection, entity);
        expect(expectedResult).toHaveLength(2);
        expect(expectedResult).toContain(entity);
      });

      it('should add only unique Employee to an array', () => {
        const entityArray: IEmployee[] = [sampleWithRequiredData, sampleWithPartialData, sampleWithFullData];
        const entityCollection: IEmployee[] = [sampleWithRequiredData];
        expectedResult = service.addEmployeeToCollectionIfMissing(entityCollection, ...entityArray);
        expect(expectedResult).toHaveLength(3);
      });

      it('should accept varargs', () => {
        const entity = sampleWithRequiredData;
        const entity2 = sampleWithPartialData;
        expectedResult = service.addEmployeeToCollectionIfMissing([], entity, entity2);
        expect(expectedResult).toEqual([entity, entity2]);
      });

      it('should accept null and undefined values', () => {
        const entity = sampleWithRequiredData;
        expectedResult = service.addEmployeeToCollectionIfMissing([], null, entity, undefined);
        expect(expectedResult).toEqual([entity]);
      });

      it('should return initial array if no Employee is added', () => {
        const entityCollection: IEmployee[] = [sampleWithRequiredData];
        expectedResult = service.addEmployeeToCollectionIfMissing(entityCollection, undefined, null);
        expect(expectedResult).toEqual(entityCollection);
      });
    });

    describe('compareEmployee', () => {
      it('should return true if both entities are null', () => {
        const entity1 = null;
        const entity2 = null;

        const compareResult = service.compareEmployee(entity1, entity2);

        expect(compareResult).toBe(true);
      });

      it('should return false if one entity is null', () => {
        const entity1 = { id: '004a716c-7d58-420f-b029-f644967e1d69' };
        const entity2 = null;

        const compareResult1 = service.compareEmployee(entity1, entity2);
        const compareResult2 = service.compareEmployee(entity2, entity1);

        expect(compareResult1).toBe(false);
        expect(compareResult2).toBe(false);
      });

      it('should return false if primaryKey differs', () => {
        const entity1 = { id: '004a716c-7d58-420f-b029-f644967e1d69' };
        const entity2 = { id: '17d5e87d-f0c0-4fac-b985-ff279089a9cd' };

        const compareResult1 = service.compareEmployee(entity1, entity2);
        const compareResult2 = service.compareEmployee(entity2, entity1);

        expect(compareResult1).toBe(false);
        expect(compareResult2).toBe(false);
      });

      it('should return true if primaryKey matches', () => {
        const entity1 = { id: '004a716c-7d58-420f-b029-f644967e1d69' };
        const entity2 = { id: '004a716c-7d58-420f-b029-f644967e1d69' };

        const compareResult1 = service.compareEmployee(entity1, entity2);
        const compareResult2 = service.compareEmployee(entity2, entity1);

        expect(compareResult1).toBe(true);
        expect(compareResult2).toBe(true);
      });
    });
  });

  describe('EmployeesService', () => {
    it('should list the employees of the params', async () => {
      const employeesService = TestBed.inject(EmployeesService);
      employeesService.employeesParams.set({ page: 0 });
      TestBed.tick();

      httpMock.expectOne({ method: 'GET' }).flush([requireRestSample]);

      await vi.waitFor(() => {
        TestBed.tick();
        expect(employeesService.employees()).toMatchObject([sampleWithRequiredData]);
      });
    });
  });

  afterEach(() => {
    httpMock.verify();
  });
});
