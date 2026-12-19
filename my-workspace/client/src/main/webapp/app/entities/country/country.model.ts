import { IRegion } from 'app/entities/region/region.model';

export interface ICountry {
  id: string;
  countryName?: string | null;
  region?: Pick<IRegion, 'id'> | null;
}

// The fields of the id of the country, which identify it.
export type CountryKey = Pick<ICountry, 'id'>;

export type NewCountry = Omit<ICountry, 'id'> & { id: null };
