import { ICountry } from 'app/entities/country/country.model';

export interface ILocation {
  id: string;
  streetAddress?: string | null;
  postalCode?: string | null;
  city?: string | null;
  stateProvince?: string | null;
  country?: Pick<ICountry, 'id'> | null;
}

// The fields of the id of the location, which identify it.
export type LocationKey = Pick<ILocation, 'id'>;

export type NewLocation = Omit<ILocation, 'id'> & { id: null };
