export type Pillar = "HIT" | "KILL" | "GAIN" | "SKILL";
export type EnemyRank = "NONE" | "FODDER" | "TROOPER" | "SERGEANT" | "CAPTAIN";
export type GainTrack = "NONE" | "WEALTH" | "STANDING";
export type SkillTier = "NONE" | "CLEVER" | "DARING" | "LEGENDARY";
export type EntrySource = "MANUAL" | "AI_SCRIBE";
export type SessionStatus = "ACTIVE" | "ARCHIVED";

export interface CharacterProfile {
  id: string;
  userId: string;
  name: string;
  archetype?: string;
  campaignName: string;
  highConcept: string;
  troubleAspect?: string;
  standingTitle: string;
  spoilsSummary: string;
  bioNotes?: string;
  hitValue: number;
  killValue: number;
  gainValue: number;
  skillValue: number;
  fodderKills: number;
  trooperKills: number;
  sergeantKills: number;
  captainKills: number;
  wealthGain: number;
  standingGain: number;
  createdAt: string;
  updatedAt: string;
}

export interface GameSession {
  id: string;
  userId: string;
  characterId: string;
  sessionNumber: number;
  title: string;
  notes: string;
  biographyRecap: string;
  status: SessionStatus;
  createdAt: string;
  updatedAt: string;
}

export interface LedgerEntry {
  id: string;
  userId: string;
  characterId: string;
  sessionId: string;
  pillar: Pillar;
  summary: string;
  detail: string;
  weightPoints: number;
  enemyRank: EnemyRank;
  gainTrack: GainTrack;
  skillTier: SkillTier;
  hitCount: number;
  source: EntrySource;
  createdAt: string;
  updatedAt: string;
}
