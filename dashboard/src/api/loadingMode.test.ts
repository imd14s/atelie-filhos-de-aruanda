/**
 * DDT — shouldShowBlockingOverlay.
 * Scenario id legend: T## happy path · BV## boundary.
 */
import { shouldShowBlockingOverlay } from './loadingMode';

interface OverlayScenario {
    id: string;
    method: string | undefined;
    backgroundRequest: boolean | undefined;
    expected: boolean;
}

const scenarios: OverlayScenario[] = [
    { id: 'T01: POST bloqueia', method: 'post', backgroundRequest: undefined, expected: true },
    { id: 'T02: PUT maiúsculo bloqueia', method: 'PUT', backgroundRequest: false, expected: true },
    { id: 'T03: GET não bloqueia', method: 'get', backgroundRequest: undefined, expected: false },
    { id: 'T04: POST em segundo plano não bloqueia', method: 'post', backgroundRequest: true, expected: false },
    { id: 'BV01: método ausente não bloqueia', method: undefined, backgroundRequest: undefined, expected: false },
];

describe('shouldShowBlockingOverlay', () => {
    it.each(scenarios)('$id', ({ method, backgroundRequest, expected }) => {
        expect(shouldShowBlockingOverlay(method, backgroundRequest)).toBe(expected);
    });
});
