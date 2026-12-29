import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter, Router } from '@angular/router';
import { Opportunity } from '../../interfaces/Opportunity';
import { OpportunityComponent } from './opportunity.component';

const opportunity: Opportunity = {
  id: 5, name: 'Cloud migration', company: null, value: 45000, status: 'OPEN', closeDate: null,
  contacts: [], customValues: {}, step: null,
};

describe('OpportunityComponent', () => {
  let component: OpportunityComponent;
  let fixture: ComponentFixture<OpportunityComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [OpportunityComponent],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])]
    })
      .compileComponents();

    fixture = TestBed.createComponent(OpportunityComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('logs a failed navigation to the opportunity details', async () => {
    const failure = new Error('navigation failed');
    const navigate = vi.spyOn(TestBed.inject(Router), 'navigate').mockRejectedValue(failure);
    const consoleError = vi.spyOn(console, 'error').mockImplementation(() => {});

    component.goToDetailsPage(opportunity);

    await vi.waitFor(() => expect(consoleError).toHaveBeenCalledWith('Error navigating to the opportunity: ', failure));
    expect(navigate).toHaveBeenCalledWith(['/opportunity', 5], { state: { opportunity } });
    consoleError.mockRestore();
  });
});
