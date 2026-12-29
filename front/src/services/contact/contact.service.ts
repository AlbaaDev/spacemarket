import { HttpClient } from '@angular/common/http';
import { inject, Injectable, signal } from '@angular/core';
import { FormGroup } from '@angular/forms';
import { Observable, tap } from 'rxjs';
import { Company } from '../../interfaces/Company';
import { Contact } from '../../interfaces/Contact';
import { environment } from '../../environments/environment';
import { ApiResponse } from '../../interfaces/ApiResponse';

@Injectable({
  providedIn: 'root'
})
export class ContactService {
  private readonly http = inject(HttpClient);
  private readonly _contacts = signal<Contact[]>([]);
  readonly contacts = this._contacts.asReadonly();
  private readonly _loaded = signal(false);
  /** False until the list has arrived: an empty list then says nothing about the user's Contacts. */
  readonly loaded = this._loaded.asReadonly();
  canDeleteContacts = signal<boolean>(false);
  canClearSelection = signal<boolean>(false);

  constructor() {
    this.fetchContacts();
  }

  addContact(contactToAdd: FormGroup) {
    return this.http.post<ApiResponse<Contact>>(environment.baseUrl + '/contacts/', contactToAdd, { withCredentials: true }).pipe(
      tap(response => {
        this._contacts.update(contacts => [...contacts, response.data]);
      })
    );
  }

  editContact(contactToEdit: Contact) {
    return this.http.patch<ApiResponse<Contact>>(environment.baseUrl + '/contacts/', contactToEdit, { withCredentials: true }).pipe(
      tap(() => {
        let contactIndex = this._contacts().findIndex(contact => contact.id == contactToEdit.id);
        let updatedContacts = this._contacts()[contactIndex] = contactToEdit;
        let filteredContacts = this._contacts().filter((contact) => contact.id !== contactToEdit.id);
        this._contacts.update(contacts => [...filteredContacts, updatedContacts]);
        this.canClearSelection.set(true);
      })
    );
  }

  getContacts(): Observable<ApiResponse<Contact[]>> {
    return this.http.get<ApiResponse<Contact[]>>(environment.baseUrl + '/contacts/', { withCredentials: true });
  }

  deleteContactById(id: number) {
    return this.http.delete<void>(environment.baseUrl + `/contacts/${id}`, { withCredentials: true }).pipe(
      tap(() => {
        this._contacts.update(contacts => contacts.filter((contact) => contact.id !== id));
        this.canDeleteContacts.set(false);
      })
    );
  }

  /** A deleted Company leaves its Contacts without a Company, as the backend does. */
  forgetCompany(companyId: number) {
    this._contacts.update(contacts => contacts.map(contact =>
      contact.company?.id === companyId ? { ...contact, company: null } : contact));
  }

  /** The Contacts of a saved Company are linked to it, and those it no longer has are left without one, as the backend does. */
  setCompanyContacts({ id, name, contacts }: Pick<Company, 'id' | 'name' | 'contacts'>) {
    const linked = new Set((contacts ?? []).map(contact => contact.id));
    this._contacts.update(all => all.map(contact => {
      if (linked.has(contact.id)) return { ...contact, company: { id, name } };
      return contact.company?.id === id ? { ...contact, company: null } : contact;
    }));
  }

  private fetchContacts(): void {
    this.getContacts().subscribe({
      next: (response) => {
        if (response?.data) {
          this._contacts.set(response.data);
          this._loaded.set(true);
        } else {
          console.warn('empty contacts response', response);
        }
      },
      error: (error) => {
        console.error('Error loading contacts:', error);
      }
    });
  }
}
