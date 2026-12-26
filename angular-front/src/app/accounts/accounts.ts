import {Component, inject} from '@angular/core';
import {HttpClient} from '@angular/common/http';
import {AsyncPipe, DatePipe, DecimalPipe} from '@angular/common';
import {Account, AccountListState, RequestStatus} from '../model/account.model';
import {catchError, map, Observable, of} from 'rxjs';
import {LoadingService} from '../services/loading';

@Component({
  selector: 'app-accounts',
  imports: [AsyncPipe, DatePipe, DecimalPipe],
  templateUrl: './accounts.html',
  styleUrl: './accounts.css',
})
export class Accounts {
  private http = inject(HttpClient);
  public loadingService = inject(LoadingService);
  // @ts-ignore
  accounts$: Observable<AccountListState> = this.http.get<Account[]>
  ("http://localhost:9999/EBANK-SERVICE/accounts")
    .pipe(
      map(resp => {
        return {accounts:resp, status:RequestStatus.SUCCESS}
      }),
      catchError((err,caught) => {
        return of({status: RequestStatus.ERROR, errorMessage: err.statusText})
      })
    )
  protected readonly RequestStatus = RequestStatus;

  totalBalance(accounts: Account[] = []): number {
    return accounts.reduce((total, account) => total + (account.balance ?? 0), 0);
  }

  countType(accounts: Account[] = [], type: string): number {
    return accounts.filter((account) => account.type === type).length;
  }
}
