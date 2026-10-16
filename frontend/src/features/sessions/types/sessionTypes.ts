export interface AcademicDegree {
  code: string;
  degreeKey: string;
  description: string;
  isActive: boolean;
}

export interface AcademicDegreeSummary {
  code: string;
  degreeKey: string;
  description: string;
}

export interface Speaker {
  code: string;
  names: string;
  paternalSurname: string;
  maternalSurname?: string | null;
  fullName: string;
  academicDegree?: AcademicDegreeSummary | null;
  biography?: string | null;
  isActive: boolean;
  createdAt?: string;
}

export interface CreateSpeakerDTO {
  names: string;
  paternalSurname: string;
  maternalSurname?: string;
  academicDegreeCode?: string;
  biography?: string;
}

export interface ConferenceDay {
  code: string;
  date: string;
  isActive: boolean;
  congress?: {
    code: string;
    acronym: string;
    name: string;
  };
}

export interface CreateConferenceDayDTO {
  date: string;
}

export interface TimeBlock {
  code: string;
  startTime: string;
  endTime: string;
  isActive: boolean;
}

export interface CreateTimeBlockDTO {
  startTime: string;
  endTime: string;
}

export interface Location {
  code: string;
  name: string;
  isActive: boolean;
}

export interface Presentation {
  code: string;
  title: string;
  description?: string | null;
  isActive: boolean;
}

export interface CreatePresentationDTO {
  title: string;
  description?: string;
}

export interface CreatePresentationSessionDTO {
  presentationCode: string;
  timeBlockCode: string;
  locationCode: string;
}

export interface PresentationSpeaker {
  speakerCode: string;
  fullName: string;
  academicDegree?: AcademicDegreeSummary | null;
  createdAt: string;
}

export interface PresentationSession {
  code: string;
  isActive: boolean;
  presentation: {
    code: string;
    title: string;
  };
  timeBlock: {
    code: string;
    conferenceDayCode: string;
    date: string;
    startTime: string;
    endTime: string;
  };
  location: {
    code: string;
    name: string;
    capacity?: number | null;
  };
  createdAt?: string;
}
