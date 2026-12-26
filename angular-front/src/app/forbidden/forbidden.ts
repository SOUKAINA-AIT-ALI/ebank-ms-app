import { Component } from '@angular/core';

@Component({
  selector: 'app-forbidden',
  template: '<main class="container py-5"><h1>Accès refusé</h1><p>Votre compte ne possède pas le rôle requis pour cette page.</p></main>',
})
export class Forbidden { }
