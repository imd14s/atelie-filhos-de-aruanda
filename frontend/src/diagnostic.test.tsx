import React from 'react';
import { render, screen } from './test-utils';

describe('Diagnostic Test', () => {
    it('should render a simple div using customRender', () => {
        render(<div>Test</div>);
        expect(screen.getByText('Test')).toBeInTheDocument();
    });
});
