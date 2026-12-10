package skillbarter;

/** One possible two-way exchange, viewed from the signed-in student's perspective. */
public record ExchangeMatch(Student partner, Skill youTeach, Skill theyTeach,
                            Skill.Level yourCurrentLevel, Skill.Level theirCurrentLevel) {}
