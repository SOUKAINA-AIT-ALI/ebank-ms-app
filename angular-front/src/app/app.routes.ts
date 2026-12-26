import { Routes } from '@angular/router';
import {Accounts} from './accounts/accounts';
import {BotUi} from './bot-ui/bot-ui';
import {Credits} from './credits/credits';
import {Advisor} from './advisor/advisor';
import {Forbidden} from './forbidden/forbidden';
import {roleGuard} from './guards/role.guard';

export const routes: Routes = [
  { path: '', redirectTo: 'accounts', pathMatch: 'full' },
  { path: 'accounts', component: Accounts, canActivate: [roleGuard('CLIENT', 'ADVISOR')] },
  { path: 'bot', component: BotUi, canActivate: [roleGuard('CLIENT', 'ADVISOR')] },
  { path: 'credits', component: Credits, canActivate: [roleGuard('CLIENT')] },
  { path: 'advisor', component: Advisor, canActivate: [roleGuard('ADVISOR')] },
  { path: 'forbidden', component: Forbidden },
  { path: '**', redirectTo: 'accounts' }
];
