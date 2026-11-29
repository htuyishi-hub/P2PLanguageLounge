# Language Lounge — Product Direction

Language Lounge remains a language-learning and language-exchange application. Its core promise is to help learners progress from absolute beginner to confident, independent fluency while preserving the existing Academy, Community, and Live Lounge concepts.

## Product principles

- Learners choose a target language and may state their current level; placement activities help validate the starting point.
- Learning progression is skill-aware across reading, writing, listening, and speaking, using CEFR-aligned stages from Pre-A1 through C2.
- Lessons and practice activities adapt to the learner's current ability and recommend the next useful step.
- Community and Live Lounge remain complementary practice spaces, not replacements for structured learning.
- Teachers can be verified and contribute level-appropriate classes and learning support.
- App interface language is independent from target learning language and explanation language.
- Suggested interface locale may use device language and region as hints, but the learner always chooses and can change it.
- Supabase is planned for authentication and application data; LiveKit is planned for real-time audio/video. Neither integration should be represented as complete until implemented and tested.

## Delivery approach

Work on an isolated redesign branch. Preserve existing product concepts and useful functionality; replace obsolete Jami identity/communication dependencies with Supabase Auth and LiveKit only after mapping all call sites and validating migration paths. Implement localization through Android resources and app-locale support, not hardcoded translated labels.

## Learning experience

The learner's selected level is a starting point, not a permanent classification. Provide placement and periodic reassessment, report separate skill strengths, and recommend level-appropriate lessons and live practice. Do not unlock progression solely from lesson completion or XP.

## Trust and teaching

Teacher identity verification and qualification review are distinct statuses. Only approved teachers may publish classes. Class access, enrolment, and LiveKit room tokens must be authorized server-side.
